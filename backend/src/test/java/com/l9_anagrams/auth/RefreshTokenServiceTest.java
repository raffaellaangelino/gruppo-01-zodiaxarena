package com.l9_anagrams.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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

import com.l9_anagrams.auth.RefreshTokenService.Rejected;
import com.l9_anagrams.auth.RefreshTokenService.RevokedSession;
import com.l9_anagrams.auth.RefreshTokenService.Rotated;
import com.l9_anagrams.auth.RefreshTokenService.RotationResult;
import com.l9_anagrams.auth.config.JwtProperties;
import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.entity.RefreshToken;

class RefreshTokenServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
	private static final Duration REFRESH_TTL = Duration.ofDays(7);
	private static final String RAW = "raw-refresh-token";

	private final RefreshTokenRepo repo = mock(RefreshTokenRepo.class);
	private final AppUserRepo appUserRepo = mock(AppUserRepo.class);
	private RefreshTokenService service;
	private AppUser user;

	@BeforeEach
	void setUp() {
		JwtProperties props = new JwtProperties("secret", Duration.ofMinutes(15), REFRESH_TTL, false);
		service = new RefreshTokenService(repo, appUserRepo, props, Clock.fixed(NOW, ZoneOffset.UTC));
		user = new AppUser();
		user.setId(7L);
		user.setEmail("player@example.com");
		when(appUserRepo.getReferenceById(7L)).thenReturn(user);
		when(repo.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void issueStoresOnlyTheHashOfA32ByteBase64UrlToken() {
		String raw = service.issue(7L, "session-1");

		RefreshToken saved = captureSaved();
		assertEquals(32, Base64.getUrlDecoder().decode(raw).length);
		assertEquals(RefreshTokenService.hash(raw), saved.getTokenHash());
		assertNotEquals(raw, saved.getTokenHash());
		assertEquals(64, saved.getTokenHash().length());
		assertEquals(user, saved.getAppUser());
		assertEquals(NOW, saved.getCreatedAt());
		assertEquals(NOW.plus(REFRESH_TTL), saved.getExpiresAt());
		assertNull(saved.getRevokedAt());
		assertEquals("session-1", saved.getSessionId());
	}

	@Test
	void rotateRevokesTheUsedTokenAndIssuesANewOne() {
		RefreshToken current = token(NOW.plus(Duration.ofDays(1)), null);
		when(repo.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(current));

		RotationResult result = service.rotate(RAW);

		Rotated rotated = assertInstanceOf(Rotated.class, result);
		assertEquals(7L, rotated.userId());
		assertEquals("player@example.com", rotated.email());
		assertNotEquals(RAW, rotated.refreshToken());
		assertEquals(NOW, current.getRevokedAt());
		RefreshToken saved = captureSaved();
		assertEquals(RefreshTokenService.hash(rotated.refreshToken()), saved.getTokenHash());
		assertEquals(NOW.plus(REFRESH_TTL), saved.getExpiresAt());
		// La rotazione resta nella stessa sessione
		assertEquals("session-1", rotated.sessionId());
		assertEquals("session-1", saved.getSessionId());
	}

	@Test
	void rotatingATokenFromBeforeSessionsStartsOne() {
		RefreshToken old = token(NOW.plus(Duration.ofDays(1)), null);
		old.setSessionId(null);
		when(repo.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(old));

		Rotated rotated = assertInstanceOf(Rotated.class, service.rotate(RAW));

		assertNotNull(rotated.sessionId());
		assertEquals(rotated.sessionId(), captureSaved().getSessionId());
	}

	@Test
	void rotateWithRevokedTokenRevokesEveryTokenOfTheUser() {
		RefreshToken reused = token(NOW.plus(Duration.ofDays(1)), NOW.minusSeconds(60));
		when(repo.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(reused));

		RotationResult result = service.rotate(RAW);

		assertInstanceOf(Rejected.class, result);
		verify(repo).revokeAllActive(7L, NOW);
		verify(repo, never()).save(any());
	}

	@Test
	void rotateWithExpiredTokenIsRejected() {
		RefreshToken expired = token(NOW.minusSeconds(1), null);
		when(repo.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(expired));

		assertInstanceOf(Rejected.class, service.rotate(RAW));
		assertNull(expired.getRevokedAt());
		verify(repo, never()).save(any());
		verify(repo, never()).revokeAllActive(anyLong(), any());
	}

	@Test
	void rotateWithUnknownOrMissingTokenIsRejected() {
		when(repo.findByTokenHash(anyString())).thenReturn(Optional.empty());

		assertInstanceOf(Rejected.class, service.rotate(RAW));
		assertInstanceOf(Rejected.class, service.rotate(null));
		assertInstanceOf(Rejected.class, service.rotate(""));
		verify(repo, never()).save(any());
	}

	@Test
	void revokeMarksTheTokenAndAFollowingRotateIsRejected() {
		RefreshToken current = token(NOW.plus(Duration.ofDays(1)), null);
		when(repo.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(current));

		Optional<RevokedSession> closed = service.revoke(RAW);

		assertEquals(Optional.of(new RevokedSession(7L, "session-1")), closed);
		assertEquals(NOW, current.getRevokedAt());
		assertInstanceOf(Rejected.class, service.rotate(RAW));
	}

	@Test
	void revokeIsIdempotent() {
		Instant earlier = NOW.minusSeconds(60);
		RefreshToken revoked = token(NOW.plus(Duration.ofDays(1)), earlier);
		when(repo.findByTokenHash(anyString())).thenReturn(Optional.of(revoked));

		assertTrue(service.revoke(RAW).isEmpty());
		assertTrue(service.revoke(null).isEmpty());

		assertEquals(earlier, revoked.getRevokedAt());
	}

	@Test
	void purgeDeletesExpiredOrRevokedTokensOfTheUser() {
		service.purge(7L);

		verify(repo).deleteExpiredOrRevoked(eq(7L), eq(NOW));
	}

	private RefreshToken token(Instant expiresAt, Instant revokedAt) {
		RefreshToken token = new RefreshToken(user, RefreshTokenService.hash(RAW), NOW.minus(Duration.ofDays(1)), expiresAt,
				"session-1");
		token.setRevokedAt(revokedAt);
		return token;
	}

	private RefreshToken captureSaved() {
		ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
		verify(repo).save(captor.capture());
		assertTrue(captor.getValue().getTokenHash().matches("[0-9a-f]{64}"));
		return captor.getValue();
	}
}
