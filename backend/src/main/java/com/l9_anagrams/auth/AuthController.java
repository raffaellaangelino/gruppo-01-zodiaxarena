package com.l9_anagrams.auth;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.auth.AuthSessionService.AuthSession;
import com.l9_anagrams.auth.dto.AuthResponseDto;
import com.l9_anagrams.auth.dto.LoginRequestDto;
import com.l9_anagrams.auth.dto.NicknameAvailabilityResponseDto;
import com.l9_anagrams.auth.dto.PasswordResetConfirmRequestDto;
import com.l9_anagrams.auth.dto.PasswordResetRequestDto;
import com.l9_anagrams.auth.dto.RegistrationPreviewRequestDto;
import com.l9_anagrams.auth.dto.RegistrationPreviewResponseDto;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.service.RegistrationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Login, session refresh and logout, registration onboarding endpoints")
public class AuthController {
	private final AuthenticationManager authManager;
	private final AuthSessionService authSessionService;
	private final RegistrationService registrationService;
	private final PasswordResetService passwordResetService;

	public AuthController(
			AuthenticationManager authManager,
			AuthSessionService authSessionService,
			RegistrationService registrationService,
			PasswordResetService passwordResetService) {
		this.authManager = authManager;
		this.authSessionService = authSessionService;
		this.registrationService = registrationService;
		this.passwordResetService = passwordResetService;
	}

	@PostMapping("/login")
	@Operation(summary = "Log in", description = """
			Authenticate with email and password. Sets two HttpOnly cookies: za_access (access token JWT, \
			Path=/api) and za_refresh (refresh token, Path=/api/auth). The response body also carries \
			"expiresIn" (access token validity in seconds) and the deprecated "token" field.""")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Authentication succeeded; za_access and za_refresh cookies set", headers = @Header(name = "Set-Cookie", description = "za_access and za_refresh HttpOnly cookies"), content = @Content(schema = @Schema(implementation = AuthResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Invalid credentials", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto req) {
		Authentication auth = authManager.authenticate(
				new UsernamePasswordAuthenticationToken(req.email(), req.password()));
		AuthSession session = authSessionService.login((AppUserPrincipal) auth.getPrincipal());
		return ResponseEntity.ok()
				.headers(session.cookieHeaders())
				.body(new AuthResponseDto(session.accessToken(), session.expiresIn(), session.admin()));
	}

	@PostMapping("/refresh")
	@Operation(summary = "Refresh session", description = """
			No body: reads the za_refresh cookie, revokes it and issues a new access token and a new \
			refresh token (rotation), both as cookies. Reusing an already revoked refresh token revokes \
			every session of the user. On 401 both cookies are cleared.""")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Session refreshed; za_access and za_refresh cookies rotated", headers = @Header(name = "Set-Cookie", description = "New za_access and za_refresh HttpOnly cookies"), content = @Content(schema = @Schema(implementation = AuthResponseDto.class))),
			@ApiResponse(responseCode = "401", description = "Refresh token missing, unknown, expired or revoked; cookies cleared", headers = @Header(name = "Set-Cookie", description = "za_access and za_refresh with Max-Age=0"), content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<?> refresh(
			@Parameter(in = ParameterIn.COOKIE, name = AuthCookies.REFRESH_COOKIE, description = "Refresh token (HttpOnly cookie)") @CookieValue(name = AuthCookies.REFRESH_COOKIE, required = false) String refreshToken) {
		return authSessionService.refresh(refreshToken)
				.<ResponseEntity<?>>map(session -> ResponseEntity.ok()
						.headers(session.cookieHeaders())
						.body(new AuthResponseDto(session.accessToken(), session.expiresIn(), session.admin())))
				.orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.headers(authSessionService.clearedCookieHeaders())
						.body(new ApiErrorResponse(HttpStatus.UNAUTHORIZED.value(), ApiErrorCode.UNAUTHORIZED.name(),
								"Refresh token is missing, expired or revoked", Map.of())));
	}

	@PostMapping("/logout")
	@Operation(summary = "Log out", description = """
			Revokes the refresh token of the za_refresh cookie (if any) and clears both auth cookies. \
			Public and idempotent: works even with an expired access token.""")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Logged out; cookies cleared", headers = @Header(name = "Set-Cookie", description = "za_access and za_refresh with Max-Age=0"))
	})
	public ResponseEntity<Void> logout(
			@Parameter(in = ParameterIn.COOKIE, name = AuthCookies.REFRESH_COOKIE, description = "Refresh token (HttpOnly cookie)") @CookieValue(name = AuthCookies.REFRESH_COOKIE, required = false) String refreshToken) {
		authSessionService.logout(refreshToken);
		return ResponseEntity.noContent()
				.headers(authSessionService.clearedCookieHeaders())
				.build();
	}

	@PostMapping("/register/preview")
	@Operation(summary = "Preview registration", description = "Calculate the Sun sign, proposed faction, and welcome package without creating an account.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Preview calculated", content = @Content(schema = @Schema(implementation = RegistrationPreviewResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Invalid birth date", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public RegistrationPreviewResponseDto previewRegistration(
			@Valid @RequestBody RegistrationPreviewRequestDto request) {
		return registrationService.preview(request.birthDate());
	}

	// Limite di richieste per IP: IpRateLimitFilter (429 TOO_MANY_REQUESTS)
	@GetMapping("/nickname-available")
	@Operation(summary = "Check nickname availability", description = "Check nickname format and whether it is already taken.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Availability result; invalid or taken names are returned with a code", content = @Content(schema = @Schema(implementation = NicknameAvailabilityResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Nickname parameter is missing", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public NicknameAvailabilityResponseDto checkNicknameAvailability(
			@Parameter(description = "Nickname to check", example = "star_player") @RequestParam String nickname) {
		return registrationService.checkNicknameAvailability(nickname);
	}

	@PostMapping("/password-reset")
	@Operation(summary = "Request password reset", description = """
			Public. If the email belongs to an account, sends it a link with a one-time token ({frontend}/reset-password?token=..., valid 30 minutes by default); a new request replaces the previous token. Within 1 minute of the last request for the same account (PASSWORD_RESET_COOLDOWN) no email is sent and the previous token stays valid. At most 5 requests per IP every 15 minutes (PASSWORD_RESET_RATE_LIMIT, PASSWORD_RESET_RATE_WINDOW), then 429 with Retry-After. Always 204, whether the email exists or not.""")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Request accepted (the email may or may not exist)"),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "429", description = "TOO_MANY_REQUESTS: too many requests from this IP, retry after Retry-After seconds", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequestDto request) {
		passwordResetService.request(request.email());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/password-reset/confirm")
	@Operation(summary = "Confirm password reset", description = """
			Public. Sets the new password with the token received by email. The token can be used once; 			every session of the user is closed (SSE streams receive SESSION_REVOKED): the user logs in 			again with the new password.""")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Password changed"),
			@ApiResponse(responseCode = "400", description = "RESET_TOKEN_INVALID (token unknown, expired or already used) or VALIDATION_ERROR (newPassword 8-72 characters)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<Void> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequestDto request) {
		passwordResetService.confirm(request.token(), request.newPassword());
		return ResponseEntity.noContent().build();
	}
}
