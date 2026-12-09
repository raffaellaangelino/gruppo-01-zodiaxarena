package com.l9_anagrams.integration.engine.exception;

import java.util.Objects;

import org.springframework.http.HttpStatus;

/**
 * Errore di una chiamata all'engine, con lo stato HTTP da restituire.
 *
 * <p>
 * {@code 400} significa mazzo rifiutato e ha il giocatore ({@code PLAYER1} o {@code PLAYER2});
 * {@code 502} è una risposta illeggibile, {@code 503} e {@code 504} un engine irraggiungibile o lento.
 */
public class EngineClientException extends RuntimeException {
	private final HttpStatus status;
	private final String player;

	public EngineClientException(HttpStatus status, String player, String message) {
		super(message);
		this.status = Objects.requireNonNull(status);
		this.player = player;
	}

	public HttpStatus status() {
		return status;
	}

	public String player() {
		return player;
	}
}