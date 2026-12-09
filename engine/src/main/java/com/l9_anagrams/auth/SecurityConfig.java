package com.l9_anagrams.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Sicurezza dell'engine: risponde solo al backend, che si autentica con l'header X-API-KEY.
 *
 * <p>
 * La chiave arriva da {@code security.api-key} oppure da {@code zodiax.api-key} (variabile
 * API_KEY, la stessa che il backend usa come ENGINE_API_KEY). Senza sessioni e senza CSRF: non ci
 * sono browser che chiamano l'engine. Con {@code security.enabled=false} è tutto aperto, solo per
 * lo sviluppo e i test.
 * </p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Value("${security.api-key:${zodiax.api-key:}}")
	private String apiKey;

	private static final String[] PUBLIC_ENDPOINTS = {
			"/actuator/health",
			// Spring inoltra qui gli errori: se è protetto, ogni errore diventa 401
			"/error",
	};

	/** Configurazione predefinita: tutto protetto da X-API-KEY tranne {@link #PUBLIC_ENDPOINTS}. */
	@Bean
	@ConditionalOnProperty(name = "security.enabled", havingValue = "true", matchIfMissing = true)
	public SecurityFilterChain enabledSecurityFilterChain(HttpSecurity http) {
		return http
				.csrf(ahc -> ahc.disable())
				.authorizeHttpRequests(authReg -> authReg
						.requestMatchers(PUBLIC_ENDPOINTS).permitAll()
						.anyRequest().authenticated())
				.httpBasic(Customizer.withDefaults())
				.sessionManagement(httpSecConfig -> httpSecConfig
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.addFilterBefore(new AuthFilter(apiKey), UsernamePasswordAuthenticationFilter.class).build();

	}

	/** Tutto aperto, senza chiave: mai in produzione. */
	@Bean
	@ConditionalOnProperty(name = "security.enabled", havingValue = "false")
	public SecurityFilterChain disabledSecurityFilterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(ahc -> ahc.disable())
				.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
				.build();
	}
}