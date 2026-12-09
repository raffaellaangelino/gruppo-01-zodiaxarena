package com.l9_anagrams.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.l9_anagrams.auth.config.JwtProperties;
import com.l9_anagrams.auth.config.SecurityConfig;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.auth.jwt.JwtAuthFilter;
import com.l9_anagrams.auth.jwt.JwtService;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.service.BackofficeAuditLogger;
import com.l9_anagrams.service.BackofficeCardService;
import com.l9_anagrams.service.BackofficePackService;
import com.l9_anagrams.service.MissionBackofficeService;
import com.l9_anagrams.service.RegistrationService;

/** Matrice di accesso al backoffice: anonimo 401, giocatore 404 (l'area non si rivela), admin ok. */
@WebMvcTest(controllers = { BackofficeCardController.class, BackofficePackController.class,
		BackofficeMissionController.class, BackofficeAdminController.class })
@EnableConfigurationProperties(JwtProperties.class)
@Import({ SecurityConfig.class, JwtAuthFilter.class, JwtService.class, AuthCookies.class })
class BackofficeAccessTest {
	private static final String ADMIN_EMAIL = "admin@example.com";
	private static final String USER_EMAIL = "player@example.com";
	private static final String ADMIN_USER_BODY = """
			{"email":"new@example.com","password":"Password1!","nickName":"NewAdmin","birthDate":"1990-01-01"}""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@MockitoBean
	private BackofficeCardService cardService;

	@MockitoBean
	private BackofficePackService packService;

	@MockitoBean
	private MissionBackofficeService missionService;

	@MockitoBean
	private RegistrationService registrationService;

	@MockitoBean
	private BackofficeAuditLogger audit;

	private final AppUserPrincipal admin = new AppUserPrincipal(
			1L, ADMIN_EMAIL, "hash", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
	private final AppUserPrincipal user = new AppUserPrincipal(
			2L, USER_EMAIL, "hash", List.of(new SimpleGrantedAuthority("ROLE_USER")));

	@BeforeEach
	void setUp() {
		when(userDetailsService.loadUserByUsername(ADMIN_EMAIL)).thenReturn(admin);
		when(userDetailsService.loadUserByUsername(USER_EMAIL)).thenReturn(user);
		when(cardService.getAll()).thenReturn(List.of());
		when(packService.getAll()).thenReturn(List.of());
		when(missionService.list()).thenReturn(List.of());
	}

	private String bearer(AppUserPrincipal principal) {
		return "Bearer " + jwtService.generateToken(principal);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/backoffice/cards", "/api/backoffice/packs", "/api/backoffice/missions" })
	void anonymousGets401(String path) throws Exception {
		mvc.perform(get(path))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/backoffice/cards", "/api/backoffice/packs", "/api/backoffice/missions",
			"/api/backoffice/cards/1", "/api/backoffice/does-not-exist" })
	void playerGets404AsIfTheAreaDidNotExist(String path) throws Exception {
		mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(user)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
				// Stesso messaggio di un percorso inesistente (ApiErrorController)
				.andExpect(jsonPath("$.message").value("No static resource " + path.substring(1) + "."));
	}

	@Test
	void playerCannotCreateAdmins() throws Exception {
		mvc.perform(post("/api/backoffice/admin-users")
				.header(HttpHeaders.AUTHORIZATION, bearer(user))
				.contentType(MediaType.APPLICATION_JSON)
				.content(ADMIN_USER_BODY))
				.andExpect(status().isNotFound());
	}

	@Test
	void playerWithAnAccessCookieGets404Too() throws Exception {
		mvc.perform(get("/api/backoffice/packs")
				.cookie(new jakarta.servlet.http.Cookie(AuthCookies.ACCESS_COOKIE, jwtService.generateToken(user))))
				.andExpect(status().isNotFound());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/backoffice/cards", "/api/backoffice/packs", "/api/backoffice/missions" })
	void adminGetsTheData(String path) throws Exception {
		mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("[")));
	}
}
