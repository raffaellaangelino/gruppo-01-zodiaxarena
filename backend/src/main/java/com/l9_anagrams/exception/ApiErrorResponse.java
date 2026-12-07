package com.l9_anagrams.exception;

import java.util.List;
import java.util.Map;

/**
 * Corpo di ogni risposta di errore.
 *
 * @param code        un valore di {@link ApiErrorCode}, su cui il frontend decide cosa mostrare
 * @param fieldErrors errori per campo della validazione, oppure dettagli come {@code rules} o {@code reason};
 *                    vuoto se non ce ne sono
 */
public record ApiErrorResponse(
		int status,
		String code,
		String message,
		Map<String, List<String>> fieldErrors) {
}