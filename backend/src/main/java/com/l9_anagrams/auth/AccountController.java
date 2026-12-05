package com.l9_anagrams.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.AuthSessionService.AuthSession;
import com.l9_anagrams.auth.dto.AuthResponseDto;
import com.l9_anagrams.auth.dto.EmailChangeRequestDto;
import com.l9_anagrams.auth.dto.PasswordChangeRequestDto;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.exception.ApiErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/account")
@Tag(name = "Account", description = "Change password and email of the authenticated user")
@SecurityRequirement(name = "bearerAuth")
public class AccountController {
	private final AccountService accountService;
	private final UserDetailsService userDetailsService;
	private final AuthSessionService authSessionService;

	public AccountController(
			AccountService accountService,
			UserDetailsService userDetailsService,
			AuthSessionService authSessionService) {
		this.accountService = accountService;
		this.userDetailsService = userDetailsService;
		this.authSessionService = authSessionService;
	}

	@PutMapping("/password")
	@Operation(summary = "Change password", description = """
			Requires the current password. Closes every session of the user (access tokens issued before, \
			refresh tokens, SSE streams, which receive SESSION_REVOKED) and opens a new one for the caller: \
			new za_access and za_refresh cookies, same body as login.""")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Password changed; new session cookies set", headers = @Header(name = "Set-Cookie", description = "New za_access and za_refresh HttpOnly cookies"), content = @Content(schema = @Schema(implementation = AuthResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed (newPassword 8-72 characters)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "422", description = "WRONG_PASSWORD: current password is wrong", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<AuthResponseDto> changePassword(
			@AuthenticationPrincipal AppUserPrincipal user,
			@Valid @RequestBody PasswordChangeRequestDto request) {
		String email = accountService.changePassword(user.userId(), request.currentPassword(), request.newPassword());
		return newSession(email);
	}

	@PutMapping("/email")
	@Operation(summary = "Change email", description = """
			Requires the current password; the new email is not verified. The email is the login and the \
			subject of the access token, so every session is closed (as for the password change) and the \
			caller gets a new one: new za_access and za_refresh cookies, same body as login. \
			Same email as the current one: nothing changes.""")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Email changed; new session cookies set", headers = @Header(name = "Set-Cookie", description = "New za_access and za_refresh HttpOnly cookies"), content = @Content(schema = @Schema(implementation = AuthResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "EMAIL_TAKEN: email already used by another account", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "422", description = "WRONG_PASSWORD: password is wrong", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<AuthResponseDto> changeEmail(
			@AuthenticationPrincipal AppUserPrincipal user,
			@Valid @RequestBody EmailChangeRequestDto request) {
		String email = accountService.changeEmail(user.userId(), request.email(), request.password());
		return newSession(email);
	}

	/** Sessione nuova per chi ha fatto il cambio: le altre sono già state chiuse. */
	private ResponseEntity<AuthResponseDto> newSession(String email) {
		AppUserPrincipal principal = (AppUserPrincipal) userDetailsService.loadUserByUsername(email);
		AuthSession session = authSessionService.start(principal);
		return ResponseEntity.ok()
				.headers(session.cookieHeaders())
				.body(new AuthResponseDto(session.accessToken(), session.expiresIn(), session.admin()));
	}
}
