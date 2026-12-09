package com.l9_anagrams.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.l9_anagrams.auth.AdminBootstrap.Outcome;
import com.l9_anagrams.auth.config.AdminBootstrapProperties;
import com.l9_anagrams.auth.dto.AdminUserCreateRequestDto;
import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.Role;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.service.BackofficeAuditLogger;
import com.l9_anagrams.service.RegistrationService;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class AdminBootstrapTest {
	private static final AdminBootstrapProperties COMPLETE =
			new AdminBootstrapProperties(" Admin@Zodiax.test ", "Str0ngPassword!", "Admin", "1990-05-10");

	private final AppUserRepo appUserRepo = mock(AppUserRepo.class);
	private final RegistrationService registrationService = mock(RegistrationService.class);
	private final BackofficeAuditLogger audit = mock(BackofficeAuditLogger.class);
	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	private AdminBootstrap bootstrap(AdminBootstrapProperties properties) {
		return new AdminBootstrap(properties, appUserRepo, registrationService, validator, audit);
	}

	@Test
	void createsTheFirstAdminWhenNoneExists() {
		when(appUserRepo.existsByRole(Role.ADMIN)).thenReturn(false);
		PlayerResponseDto player = mock(PlayerResponseDto.class);
		when(player.appUserId()).thenReturn(1L);
		when(player.nickName()).thenReturn("Admin");
		when(registrationService.registerAdmin(any()))
				.thenReturn(new RegistrationService.RegistrationResult(player, God.EFESTO, "admin@zodiax.test"));

		assertEquals(Outcome.CREATED, bootstrap(COMPLETE).bootstrap());

		ArgumentCaptor<AdminUserCreateRequestDto> request = ArgumentCaptor.forClass(AdminUserCreateRequestDto.class);
		verify(registrationService).registerAdmin(request.capture());
		assertEquals("Admin@Zodiax.test", request.getValue().email());
		assertEquals("Admin", request.getValue().nickName());
		assertEquals(LocalDate.of(1990, 5, 10), request.getValue().birthDate());
		verify(audit).record(BackofficeAuditLogger.Action.CREATE, BackofficeAuditLogger.Entity.ADMIN_USER, 1L,
				"bootstrap nickName=Admin");
	}

	@Test
	void isNotRepeatedWhenAnAdminAlreadyExists() {
		when(appUserRepo.existsByRole(Role.ADMIN)).thenReturn(true);

		assertEquals(Outcome.ADMIN_ALREADY_PRESENT, bootstrap(COMPLETE).bootstrap());
		verify(registrationService, never()).registerAdmin(any());
	}

	@Test
	void isDisabledWithoutVariables() {
		assertEquals(Outcome.DISABLED, bootstrap(new AdminBootstrapProperties("", "", "", "")).bootstrap());
		assertEquals(Outcome.DISABLED, bootstrap(new AdminBootstrapProperties(null, null, null, null)).bootstrap());
		verify(appUserRepo, never()).existsByRole(any());
	}

	@Test
	void incompleteVariablesDoNothing() {
		assertEquals(Outcome.INCOMPLETE,
				bootstrap(new AdminBootstrapProperties("admin@zodiax.test", "", "Admin", "1990-05-10")).bootstrap());
		verify(registrationService, never()).registerAdmin(any());
	}

	@Test
	void invalidDataIsRejectedBeforeRegistering() {
		when(appUserRepo.existsByRole(Role.ADMIN)).thenReturn(false);

		assertEquals(Outcome.INVALID,
				bootstrap(new AdminBootstrapProperties("not-an-email", "short", "Admin", "1990-05-10")).bootstrap());
		assertEquals(Outcome.INVALID,
				bootstrap(new AdminBootstrapProperties("admin@zodiax.test", "Str0ngPassword!", "Admin", "10/05/1990"))
						.bootstrap());
		verify(registrationService, never()).registerAdmin(any());
	}

	@Test
	void takenEmailOrNicknameDoesNotStopTheStartup() {
		when(appUserRepo.existsByRole(Role.ADMIN)).thenReturn(false);
		when(registrationService.registerAdmin(any()))
				.thenThrow(new ConflictException(ApiErrorCode.EMAIL_TAKEN, "Email already registered"));

		assertEquals(Outcome.CONFLICT, bootstrap(COMPLETE).bootstrap());
	}

	@Test
	void propertiesNeverPrintThePassword() {
		assertEquals(false, COMPLETE.toString().contains("Str0ngPassword!"));
	}
}
