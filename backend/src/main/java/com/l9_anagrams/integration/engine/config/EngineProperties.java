package com.l9_anagrams.integration.engine.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Collegamento all'engine ({@code engine.*}).
 *
 * @param apiKey         chiave inviata in {@code X-API-KEY}; se manca ogni chiamata risponde 503
 * @param connectTimeout tempo massimo per aprire la connessione
 * @param readTimeout    tempo massimo di attesa della risposta; oltre diventa 504
 */
@ConfigurationProperties(prefix = "engine")
public record EngineProperties(
		String baseUrl,
		String apiKey,
		Duration connectTimeout,
		Duration readTimeout) {
}