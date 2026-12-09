package com.l9_anagrams.integration.engine.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Corpo d'errore di {@link EngineClientAdvice}; {@code player} manca se l'errore non riguarda un mazzo. */
public record EngineClientError(
		@JsonInclude(JsonInclude.Include.NON_NULL) String player,
		String message) {
}