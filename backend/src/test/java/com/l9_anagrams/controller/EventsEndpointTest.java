package com.l9_anagrams.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.l9_anagrams.auth.config.JwtProperties;
import com.l9_anagrams.auth.config.SecurityConfig;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.auth.jwt.JwtAuthFilter;
import com.l9_anagrams.auth.jwt.JwtService;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.service.ChallengeService;
import com.l9_anagrams.service.ExpirationService;
import com.l9_anagrams.service.NotificationSseRegistry;

/** Stream SSE (B20): percorso nuovo /api/events e vecchio /api/challenges/events, legati alla sessione del token. */
@WebMvcTest(controllers = ChallengeController.class)
@EnableConfigurationProperties(JwtProperties.class)
@Import({ SecurityConfig.class, JwtAuthFilter.class, JwtService.class, AuthCookies.class })
class EventsEndpointTest {

	private static final String EMAIL = "player@example.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@MockitoBean
	private AuthenticationManager authenticationManager;

	@MockitoBean
	private ChallengeService challengeService;

	@MockitoBean
	private ExpirationService expirationService;

	@MockitoBean
	private NotificationSseRegistry sseRegistry;

	private final AppUserPrincipal principal = new AppUserPrincipal(
			7L, EMAIL, "hash", List.of(new SimpleGrantedAuthority("ROLE_USER")));

	@BeforeEach
	void setUp() {
		when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(principal);
		when(sseRegistry.subscribe(any(), any())).thenReturn(new SseEmitter(0L));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/events", "/api/challenges/events" })
	void bothPathsOpenTheStreamOfTheTokenSession(String path) throws Exception {
		mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(principal, "s1")))
				.andExpect(status().isOk())
				.andExpect(request().asyncStarted());

		verify(sseRegistry).subscribe(7L, "s1");
	}

	@Test
	void tokenWithoutSessionOpensAStreamWithoutSession() throws Exception {
		mvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(principal)))
				.andExpect(status().isOk());

		verify(sseRegistry).subscribe(7L, null);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/events", "/api/challenges/events" })
	void withoutTokenIs401(String path) throws Exception {
		mvc.perform(get(path)).andExpect(status().isUnauthorized());

		verify(sseRegistry, never()).subscribe(any(), any());
	}
}
