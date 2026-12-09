package com.l9_anagrams.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.l9_anagrams.auth.config.PasswordResetProperties;
import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.entity.PasswordResetToken;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;

class PasswordResetServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
	private static final Duration TTL = Duration.ofMinutes(30);
	private static final Duration COOLDOWN = Duration.ofMinutes(1);
	private static final String EMAIL = "lyra@example.com";

	private final PasswordResetTokenRepo tokenRepo = mock(PasswordResetTokenRepo.class);
	private final AppUserRepo appUserRepo = mock(AppUserRepo.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final PasswordResetMailer mailer = mock(PasswordResetMailer.class);
	private final SessionRevoker sessionRevoker = mock(SessionRevoker.class);
	private PasswordResetService service;
	private AppUser user;

	@BeforeEach
	void setUp() {
		PasswordResetProperties props = new PasswordResetProperties(TTL, "no-reply@zodiax.test", "http://localhost:8080",
				COOLDOWN);
		service = new PasswordResetService(tokenRepo, appUserRepo, passwordEncoder, mailer, sessionRevoker, props,
				Clock.fixed(NOW, ZoneOffset.UTC));
		user = new AppUser();
		user.setId(7L);
		user.setEmail(EMAIL);
		user.setPasswordHash("old-hash");
		when(tokenRepo.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void requestReplacesOpenTokensAndMailsTheRawToken() {
		when(appUserRepo.findByEmail(EMAIL)).thenReturn(Optional.of(user));

		service.request("  Lyra@Example.com ");

		ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
		ArgumentCaptor<String> raw = ArgumentCaptor.forClass(String.class);
		InOrder order = inOrder(tokenRepo, mailer);
		order.verify(tokenRepo).deleteAllByUser(7L);
		order.verify(tokenRepo).save(saved.capture());
		order.verify(mailer).send(org.mockito.ArgumentMatchers.eq(EMAIL), raw.capture());

		assertEquals(32, Base64.getUrlDecoder().decode(raw.getValue()).length);
		assertEquals(RefreshTokenService.hash(raw.getValue()), saved.getValue().getTokenHash());
		assertEquals(user, saved.getValue().getAppUser());
		assertEquals(NOW, saved.getValue().getCreatedAt());
		assertEquals(NOW.plus(TTL), saved.getValue().getExpiresAt());
	}

	@Test
	void requestWithinTheCooldownKeepsTheTokenAndSendsNothing() {
		when(appUserRepo.findByEmail(EMAIL)).thenReturn(Optional.of(user));
		when(tokenRepo.existsByAppUserIdAndCreatedAtAfter(7L, NOW.minus(COOLDOWN))).thenReturn(true);

		service.request(EMAIL);

		verify(tokenRepo, never()).deleteAllByUser(anyLong());
		verify(tokenRepo, never()).save(any());
		verify(mailer, never()).send(anyString(), anyString());
	}

	@Test
	void requestForUnknownEmailDoesNothing() {
		when(appUserRepo.findByEmail(anyString())).thenReturn(Optional.empty());

		service.request("nobody@example.com");

		verify(tokenRepo, never()).save(any());
		verify(tokenRepo, never()).deleteAllByUser(anyLong());
		verify(mailer, never()).send(anyString(), anyString());
	}

	@Test
	void confirmSetsThePasswordDeletesTokensAndClosesSessions() {
		when(tokenRepo.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token(NOW.plusSeconds(60))));
		when(passwordEncoder.encode("NewPassword1")).thenReturn("new-hash");

		service.confirm("raw", "NewPassword1");

		assertEquals("new-hash", user.getPasswordHash());
		verify(tokenRepo).deleteAllByUser(7L);
		verify(sessionRevoker).revokeAll(user, PasswordResetService.REVOKE_REASON);
	}

	@Test
	void confirmWithExpiredTokenIsResetTokenInvalid() {
		when(tokenRepo.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token(NOW)));

		assertInvalid("raw");
	}

	@Test
	void confirmWithUnknownOrAlreadyUsedTokenIsResetTokenInvalid() {
		when(tokenRepo.findByTokenHash(anyString())).thenReturn(Optional.empty());

		assertInvalid("raw");
	}

	private void assertInvalid(String raw) {
		ApiException e = assertThrows(ApiException.class, () -> service.confirm(raw, "NewPassword1"));
		assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
		assertEquals(ApiErrorCode.RESET_TOKEN_INVALID, e.getCode());
		assertEquals("old-hash", user.getPasswordHash());
		verify(sessionRevoker, never()).revokeAll(any(), anyString());
	}

	private PasswordResetToken token(Instant expiresAt) {
		return new PasswordResetToken(user, RefreshTokenService.hash("raw"), NOW.minusSeconds(600), expiresAt);
	}
}
