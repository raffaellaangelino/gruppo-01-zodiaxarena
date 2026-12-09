package com.l9_anagrams.auth.config;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.l9_anagrams.auth.csrf.OriginCheckFilter;
import com.l9_anagrams.auth.jwt.JwtAuthFilter;
import com.l9_anagrams.auth.ratelimit.IpRateLimitFilter;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiErrorResponse;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Catena di sicurezza: JWT stateless, endpoint pubblici e backoffice riservato agli admin.
 *
 * <p>
 * Davanti all'autenticazione ci sono i limiti per IP (B19), il controllo dell'origine (CSRF) e il
 * filtro JWT. Con il profilo {@code securitydisabled} tutto è aperto, solo per lo sviluppo.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(WebSecurityProperties.class)
public class SecurityConfig {
	/** Area del backoffice: a chi non è admin risponde 404, come se non esistesse (contratto §15). */
	public static final String BACKOFFICE_PREFIX = "/api/backoffice";

	private static final JsonMapper ERROR_MAPPER = JsonMapper.builder().build();

	private static final String[] PUBLIC_ENDPOINTS = {
			"/api/auth/login",
			"/api/auth/register",
			"/api/auth/register/preview",
			"/api/auth/nickname-available",
			"/api/auth/password-reset",
			"/api/auth/password-reset/confirm",
			// refresh e logout usano il cookie za_refresh, non l'access token:
			// il logout deve funzionare anche ad access token scaduto
			"/api/auth/refresh",
			"/api/auth/logout",
			// Spring inoltra ogni errore a /error: se fosse protetto, 404/409/422
			// arriverebbero al client come 401 (contratto §1.2, issue #48)
			"/error",
	};

	private static final String[] HEALTHCHECK_ENDPOINTS = {
			"/actuator/health",
	};

	private static final String[] SWAGGER_ENDPOINTS = {
			"/v3/api-docs/**",
			"/swagger-ui/**",
			"/swagger-ui.html",
			"/swagger-ui/"
	};

	@Bean
	@Profile("!securitydisabled")
	public SecurityFilterChain secureChain(
			HttpSecurity http,
			JwtAuthFilter jwtFilter,
			WebSecurityProperties securityProperties,
			ObjectProvider<Clock> clock) throws Exception {
		return http
				// Il CsrfFilter di Spring (token) resta spento: la protezione CSRF è il controllo
				// dell'origine di OriginCheckFilter, insieme ai cookie SameSite=Strict (B19)
				.csrf(csrf -> csrf.disable())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers(PUBLIC_ENDPOINTS).permitAll()
						.requestMatchers(HEALTHCHECK_ENDPOINTS).permitAll()
						.requestMatchers(SWAGGER_ENDPOINTS).permitAll()
						.requestMatchers(BACKOFFICE_PREFIX + "/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.exceptionHandling(e -> e
						.authenticationEntryPoint((request, response, exception) -> writeError(
								response, HttpStatus.UNAUTHORIZED,
								ApiErrorCode.UNAUTHORIZED,
								"Authentication is required"))
						.accessDeniedHandler((request, response, exception) -> {
							if (isBackoffice(request)) {
								writeNotFound(request, response);
							} else {
								writeError(response, HttpStatus.FORBIDDEN, ApiErrorCode.FORBIDDEN, "Access denied");
							}
						}))
				.addFilterBefore(new IpRateLimitFilter("GET", IpRateLimitFilter.NICKNAME_AVAILABLE_PATH,
						securityProperties.nicknameRateLimit(),
						securityProperties.nicknameRateWindow(),
						clock.getIfAvailable(Clock::systemUTC)), UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(new IpRateLimitFilter("POST", IpRateLimitFilter.PASSWORD_RESET_PATH,
						securityProperties.passwordResetRateLimit(),
						securityProperties.passwordResetRateWindow(),
						clock.getIfAvailable(Clock::systemUTC)), UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(new OriginCheckFilter(securityProperties.allowedOrigins()),
						UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
				.build();
	}

	@Bean
	@Profile("securitydisabled")
	public SecurityFilterChain openChain(HttpSecurity http) throws Exception {
		http
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
		return http.build();
	}

	private static boolean isBackoffice(HttpServletRequest request) {
		String uri = request.getRequestURI();
		return uri.equals(BACKOFFICE_PREFIX) || uri.startsWith(BACKOFFICE_PREFIX + "/");
	}

	/** Lo stesso 404 di un percorso inesistente (vedi {@code ApiErrorController}): l'area non si rivela. */
	private static void writeNotFound(HttpServletRequest request, HttpServletResponse response) throws IOException {
		writeError(response, HttpStatus.NOT_FOUND, ApiErrorCode.RESOURCE_NOT_FOUND,
				"No static resource " + request.getRequestURI().substring(1) + ".");
	}

	/** Errore nel formato comune (contratto §1.2), scritto direttamente dai filtri di sicurezza. */
	public static void writeError(
			HttpServletResponse response,
			HttpStatus status,
			ApiErrorCode code,
			String message) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		ERROR_MAPPER.writeValue(response.getOutputStream(),
				new ApiErrorResponse(status.value(), code.name(), message, Map.of()));
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
		return config.getAuthenticationManager();
	}
}
