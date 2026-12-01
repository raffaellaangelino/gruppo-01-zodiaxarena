package com.l9_anagrams.auth.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @param accessTtl    durata dell'access token JWT (e del cookie za_access)
 * @param refreshTtl   durata del refresh token (e del cookie za_refresh)
 * @param cookieSecure attributo Secure dei cookie: false solo in sviluppo su http
 */
@ConfigurationProperties(prefix = "zodiax.jwt")
@Validated
public record JwtProperties(
		@NotBlank String secretKey,
		@NotNull Duration accessTtl,
		@NotNull Duration refreshTtl,
		boolean cookieSecure) {
}
