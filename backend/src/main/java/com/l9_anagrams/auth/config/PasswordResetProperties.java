package com.l9_anagrams.auth.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Recupero della password (zodiax.password-reset.*).
 *
 * @param ttl         validità del token inviato per email
 * @param from        mittente dell'email
 * @param frontendUrl base del sito: il link è {frontendUrl}/reset-password?token=...
 * @param cooldown    intervallo minimo tra due richieste per lo stesso account: prima non parte
 *                    nessuna email e il token già inviato resta valido
 */
@ConfigurationProperties(prefix = "zodiax.password-reset")
@Validated
public record PasswordResetProperties(
		@DefaultValue("PT30M") @NotNull Duration ttl,
		@DefaultValue("no-reply@zodiax.test") @NotBlank String from,
		@DefaultValue("http://localhost:8080") @NotBlank String frontendUrl,
		@DefaultValue("PT1M") @NotNull Duration cooldown) {

	public static final String RESET_PATH = "/reset-password";

	/** Link della pagina del frontend che conferma il reset. */
	public String resetLink(String token) {
		String base = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
		return base + RESET_PATH + "?token=" + token;
	}
}
