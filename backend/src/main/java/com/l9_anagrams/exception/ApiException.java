package com.l9_anagrams.exception;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;

/**
 * Errore con stato HTTP e codice scelti da chi lo lancia (es. 503 ENGINE_UNAVAILABLE).
 *
 * <p>
 * Serve per i casi che non rientrano in {@link ConflictException} o {@link RuleViolationException}.
 * {@code details} finisce in {@code fieldErrors} della risposta, ad esempio il motivo di
 * TRADE_NO_LONGER_VALID: {@code { "reason": ["WITHDRAWN"] }}.
 */
public class ApiException extends RuntimeException {
	private final HttpStatus status;
	private final ApiErrorCode code;
	private final Map<String, List<String>> details;

	public ApiException(HttpStatus status, ApiErrorCode code, String message) {
		this(status, code, message, Map.of());
	}

	public ApiException(HttpStatus status, ApiErrorCode code, String message, Map<String, List<String>> details) {
		super(message);
		this.status = status;
		this.code = code;
		this.details = details;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public ApiErrorCode getCode() {
		return code;
	}

	public Map<String, List<String>> getDetails() {
		return details;
	}
}
