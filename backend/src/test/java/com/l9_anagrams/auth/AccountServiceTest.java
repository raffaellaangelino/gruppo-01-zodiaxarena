package com.l9_anagrams.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;

class AccountServiceTest {

	private static final String EMAIL = "lyra@example.com";

	private final AppUserRepo appUserRepo = mock(AppUserRepo.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final SessionRevoker sessionRevoker = mock(SessionRevoker.class);
	private final AccountService service = new AccountService(appUserRepo, passwordEncoder, sessionRevoker);
	private AppUser user;

	@BeforeEach
	void setUp() {
		user = new AppUser();
		user.setId(7L);
		user.setEmail(EMAIL);
		user.setPasswordHash("old-hash");
		when(appUserRepo.findById(7L)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("Current1", "old-hash")).thenReturn(true);
	}

	@Test
	void changePasswordWithRightPasswordStoresTheNewHashAndClosesSessions() {
		when(passwordEncoder.encode("NewPassword1")).thenReturn("new-hash");

		String email = service.changePassword(7L, "Current1", "NewPassword1");

		assertEquals(EMAIL, email);
		assertEquals("new-hash", user.getPasswordHash());
		verify(sessionRevoker).revokeAll(user, AccountService.PASSWORD_CHANGED);
	}

	@Test
	void changePasswordWithWrongPasswordIs422WrongPassword() {
		assertWrongPassword(() -> service.changePassword(7L, "Wrong123", "NewPassword1"));
		assertEquals("old-hash", user.getPasswordHash());
	}

	@Test
	void changeEmailNormalizesSavesAndClosesSessions() {
		when(appUserRepo.existsByEmailIgnoreCase("orion@example.com")).thenReturn(false);

		String email = service.changeEmail(7L, "  Orion@Example.com ", "Current1");

		assertEquals("orion@example.com", email);
		assertEquals("orion@example.com", user.getEmail());
		verify(appUserRepo).saveAndFlush(user);
		verify(sessionRevoker).revokeAll(user, AccountService.EMAIL_CHANGED);
	}

	@Test
	void changeEmailToTheSameEmailChangesNothing() {
		String email = service.changeEmail(7L, "LYRA@example.com", "Current1");

		assertEquals(EMAIL, email);
		verify(appUserRepo, never()).saveAndFlush(any());
		verify(sessionRevoker, never()).revokeAll(any(), anyString());
	}

	@Test
	void changeEmailToATakenEmailIs409EmailTaken() {
		when(appUserRepo.existsByEmailIgnoreCase("orion@example.com")).thenReturn(true);

		ConflictException e = assertThrows(ConflictException.class,
				() -> service.changeEmail(7L, "orion@example.com", "Current1"));

		assertEquals(ApiErrorCode.EMAIL_TAKEN, e.getCode());
		verify(sessionRevoker, never()).revokeAll(any(), anyString());
	}

	@Test
	void changeEmailRaceOnUniqueIndexIs409EmailTaken() {
		when(appUserRepo.saveAndFlush(user)).thenThrow(new DataIntegrityViolationException("duplicate"));

		ConflictException e = assertThrows(ConflictException.class,
				() -> service.changeEmail(7L, "orion@example.com", "Current1"));

		assertEquals(ApiErrorCode.EMAIL_TAKEN, e.getCode());
	}

	@Test
	void changeEmailWithWrongPasswordIs422WrongPassword() {
		assertWrongPassword(() -> service.changeEmail(7L, "orion@example.com", "Wrong123"));
		assertEquals(EMAIL, user.getEmail());
	}

	private void assertWrongPassword(Runnable call) {
		ApiException e = assertThrows(ApiException.class, call::run);
		assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, e.getStatus());
		assertEquals(ApiErrorCode.WRONG_PASSWORD, e.getCode());
		verify(sessionRevoker, never()).revokeAll(any(), anyString());
	}
}
