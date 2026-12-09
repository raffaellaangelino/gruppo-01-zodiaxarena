package com.l9_anagrams.auth.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Protezioni delle richieste ({@code zodiax.security.*}).
 *
 * @param allowedOrigins          origini ({@code schema://host[:porta]}) da cui il browser può mandare richieste
 *                                che modificano dati con i cookie di sessione: controllo CSRF di
 *                                {@code OriginCheckFilter}
 * @param nicknameRateLimit       richieste per IP ammesse in una finestra su {@code GET /api/auth/nickname-available}
 * @param nicknameRateWindow      durata della finestra del limite
 * @param passwordResetRateLimit  richieste per IP ammesse in una finestra su {@code POST /api/auth/password-reset}
 * @param passwordResetRateWindow durata della finestra del limite
 */
@ConfigurationProperties(prefix = "zodiax.security")
@Validated
public record WebSecurityProperties(
		@DefaultValue({ "http://localhost:8080", "http://localhost:5173", "http://localhost:8081" }) @NotEmpty List<String> allowedOrigins,
		@DefaultValue("30") @Positive int nicknameRateLimit,
		@DefaultValue("PT1M") @NotNull Duration nicknameRateWindow,
		@DefaultValue("5") @Positive int passwordResetRateLimit,
		@DefaultValue("PT15M") @NotNull Duration passwordResetRateWindow) {
}
