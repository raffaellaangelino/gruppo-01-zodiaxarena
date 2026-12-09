package com.l9_anagrams.auth;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.RefreshTokenService.Rejected;
import com.l9_anagrams.auth.RefreshTokenService.Rotated;
import com.l9_anagrams.auth.config.JwtProperties;
import com.l9_anagrams.auth.config.SecurityConfig;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.auth.jwt.JwtAuthFilter;
import com.l9_anagrams.auth.jwt.JwtService;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.service.NotificationSseRegistry;
import com.l9_anagrams.service.RegistrationService;

import jakarta.servlet.http.Cookie;

@WebMvcTest(controllers = { AuthController.class, AuthControllerTest.ProtectedTestController.class })
@EnableConfigurationProperties(JwtProperties.class)
@Import({ SecurityConfig.class, JwtAuthFilter.class, JwtService.class, AuthCookies.class, AuthSessionService.class,
		AuthControllerTest.ProtectedTestController.class })
class AuthControllerTest {

	/** Origine ammessa di default (zodiax.security.allowed-origins): le richieste con cookie la devono dichiarare. */
	private static final String FRONTEND_ORIGIN = "http://localhost:8080";
	private static final String EMAIL = "player@example.com";
	private static final String LOGIN_BODY = "{\"email\":\"" + EMAIL + "\",\"password\":\"Password1!\"}";
	private static final String OLD_REFRESH = "old-refresh-token";
	private static final String NEW_REFRESH = "new-refresh-token";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private AuthenticationManager authenticationManager;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@MockitoBean
	private RefreshTokenService refreshTokenService;

	@MockitoBean
	private RegistrationService registrationService;

	@MockitoBean
	private PasswordResetService passwordResetService;

	@MockitoBean
	private NotificationSseRegistry sseRegistry;

	private final AppUserPrincipal principal = new AppUserPrincipal(
			7L, EMAIL, "hash", List.of(new SimpleGrantedAuthority("ROLE_USER")));

	/** Endpoint protetto qualsiasi, per provare l'autenticazione via cookie o header. */
	@RestController
	static class ProtectedTestController {
		@GetMapping("/api/test/me")
		String me(Principal principal) {
			return principal.getName();
		}
	}

	@BeforeEach
	void setUp() {
		when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(principal);
		when(refreshTokenService.issue(eq(7L), anyString())).thenReturn(NEW_REFRESH);
	}

	@Test
	void loginSetsBothCookiesAndReturnsTokenAndExpiresIn() throws Exception {
		when(authenticationManager.authenticate(any()))
				.thenReturn(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

		MvcResult result = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(LOGIN_BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(jsonPath("$.admin").value(false))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_access="), containsString("Path=/api;"), containsString("Max-Age=900"),
						containsString("HttpOnly"), containsString("SameSite=Strict")))))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_refresh=" + NEW_REFRESH), containsString("Path=/api/auth"),
						containsString("Max-Age=604800"), containsString("HttpOnly"),
						containsString("SameSite=Strict")))))
				.andReturn();

		verify(refreshTokenService).purge(7L);
		String token = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
		assertEquals(EMAIL, jwtService.extractUsername(token));
		assertEquals(token, result.getResponse().getCookie(AuthCookies.ACCESS_COOKIE).getValue());
	}

	@Test
	void loginOfAnAdminSaysSoInBodyAndToken() throws Exception {
		AppUserPrincipal admin = new AppUserPrincipal(
				7L, EMAIL, "hash", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
		when(authenticationManager.authenticate(any()))
				.thenReturn(new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));

		MvcResult result = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(LOGIN_BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.admin").value(true))
				.andReturn();

		String token = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
		String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]),
				java.nio.charset.StandardCharsets.UTF_8);
		org.junit.jupiter.api.Assertions.assertTrue(payload.contains("\"admin\":true"), payload);
	}

	@Test
	void refreshFromAnotherOriginIsRejectedBeforeTouchingTheToken() throws Exception {
		mvc.perform(post("/api/auth/refresh")
				.header(HttpHeaders.ORIGIN, "http://evil.example")
				.cookie(new Cookie(AuthCookies.REFRESH_COOKIE, OLD_REFRESH)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("CSRF_ORIGIN_REJECTED"));

		verify(refreshTokenService, never()).rotate(anyString());
	}

	@Test
	void protectedEndpointAcceptsOnlyTheAccessCookie() throws Exception {
		mvc.perform(get("/api/test/me").cookie(new Cookie(AuthCookies.ACCESS_COOKIE, jwtService.generateToken(principal))))
				.andExpect(status().isOk())
				.andExpect(content().string(EMAIL));
	}

	@Test
	void protectedEndpointAcceptsOnlyTheBearerHeader() throws Exception {
		mvc.perform(get("/api/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(principal)))
				.andExpect(status().isOk())
				.andExpect(content().string(EMAIL));
	}

	@Test
	void protectedEndpointWithoutOrWithInvalidTokenIs401() throws Exception {
		mvc.perform(get("/api/test/me")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/test/me").cookie(new Cookie(AuthCookies.ACCESS_COOKIE, "not-a-jwt")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void accessTokenIssuedBeforeCredentialsChangeIs401() throws Exception {
		String token = jwtService.generateToken(principal);
		AppUserPrincipal changedLater = new AppUserPrincipal(7L, EMAIL, "hash", principal.authorities(),
				java.time.Instant.now().plusSeconds(60));
		when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(changedLater);

		mvc.perform(get("/api/test/me").cookie(new Cookie(AuthCookies.ACCESS_COOKIE, token)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void accessTokenIssuedAfterCredentialsChangeIsAccepted() throws Exception {
		AppUserPrincipal changedBefore = new AppUserPrincipal(7L, EMAIL, "hash", principal.authorities(),
				java.time.Instant.now().minusSeconds(60));
		when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(changedBefore);

		mvc.perform(get("/api/test/me").cookie(new Cookie(AuthCookies.ACCESS_COOKIE, jwtService.generateToken(changedBefore))))
				.andExpect(status().isOk())
				.andExpect(content().string(EMAIL));
	}

	@Test
	void passwordResetRequestIsPublicAndAlways204() throws Exception {
		mvc.perform(post("/api/auth/password-reset")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"nobody@example.com\"}"))
				.andExpect(status().isNoContent());

		verify(passwordResetService).request("nobody@example.com");
	}

	@Test
	void passwordResetConfirmWithInvalidTokenIs400ResetTokenInvalid() throws Exception {
		org.mockito.Mockito.doThrow(new com.l9_anagrams.exception.ApiException(
				org.springframework.http.HttpStatus.BAD_REQUEST,
				com.l9_anagrams.exception.ApiErrorCode.RESET_TOKEN_INVALID, "invalid"))
				.when(passwordResetService).confirm("bad", "NewPassword1");

		mvc.perform(post("/api/auth/password-reset/confirm")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"bad\",\"newPassword\":\"NewPassword1\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("RESET_TOKEN_INVALID"));
	}

	@Test
	void passwordResetConfirmWithShortPasswordIs400Validation() throws Exception {
		mvc.perform(post("/api/auth/password-reset/confirm")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"abc\",\"newPassword\":\"short\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void refreshWithValidTokenRotatesBothCookies() throws Exception {
		when(refreshTokenService.rotate(OLD_REFRESH)).thenReturn(new Rotated(7L, EMAIL, NEW_REFRESH, "session-1"));

		mvc.perform(post("/api/auth/refresh").header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN).cookie(new Cookie(AuthCookies.REFRESH_COOKIE, OLD_REFRESH)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_access="), containsString("Max-Age=900")))))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_refresh=" + NEW_REFRESH), containsString("Max-Age=604800")))));
	}

	@Test
	void refreshWithRejectedTokenIs401AndClearsCookies() throws Exception {
		when(refreshTokenService.rotate(OLD_REFRESH)).thenReturn(new Rejected());

		mvc.perform(post("/api/auth/refresh").header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN).cookie(new Cookie(AuthCookies.REFRESH_COOKIE, OLD_REFRESH)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_access=;"), containsString("Max-Age=0")))))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_refresh=;"), containsString("Max-Age=0")))));
	}

	@Test
	void refreshWithoutCookieIs401AndClearsCookies() throws Exception {
		when(refreshTokenService.rotate(null)).thenReturn(new Rejected());

		mvc.perform(post("/api/auth/refresh"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(containsString("za_refresh=;"))))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, not(hasItem(containsString("Max-Age=604800")))));
	}

	@Test
	void logoutRevokesTokenAndClearsCookiesEvenWithExpiredAccessToken() throws Exception {
		mvc.perform(post("/api/auth/logout")
				.header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
				.cookie(new Cookie(AuthCookies.REFRESH_COOKIE, OLD_REFRESH),
						new Cookie(AuthCookies.ACCESS_COOKIE, "expired-or-invalid")))
				.andExpect(status().isNoContent())
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_access=;"), containsString("Max-Age=0")))))
				.andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
						containsString("za_refresh=;"), containsString("Max-Age=0")))));

		verify(refreshTokenService).revoke(OLD_REFRESH);
	}

	@Test
	void logoutWithoutCookieIs204() throws Exception {
		mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());

		verify(refreshTokenService).revoke(null);
		verify(refreshTokenService, never()).rotate(any());
		verify(sseRegistry, never()).closeSession(any(), any(), any());
	}

	@Test
	void logoutClosesOnlyTheStreamsOfTheLoggedOutSession() throws Exception {
		when(refreshTokenService.revoke(OLD_REFRESH))
				.thenReturn(Optional.of(new RefreshTokenService.RevokedSession(7L, "session-1")));

		mvc.perform(post("/api/auth/logout").header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN).cookie(new Cookie(AuthCookies.REFRESH_COOKIE, OLD_REFRESH)))
				.andExpect(status().isNoContent());

		verify(sseRegistry).closeSession(7L, "session-1", NotificationSseRegistry.REASON_LOGOUT);
		verify(sseRegistry, never()).closeAll(any(), any());
	}

	@Test
	void loginTokenCarriesTheSessionOfItsRefreshToken() throws Exception {
		when(authenticationManager.authenticate(any()))
				.thenReturn(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

		MvcResult result = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(LOGIN_BODY))
				.andExpect(status().isOk())
				.andReturn();

		ArgumentCaptor<String> sessionId = ArgumentCaptor.forClass(String.class);
		verify(refreshTokenService).issue(eq(7L), sessionId.capture());
		String token = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
		assertEquals(sessionId.getValue(), jwtService.parse(token).sessionId());
	}
}
