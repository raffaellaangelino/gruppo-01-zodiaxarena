package com.l9_anagrams.enums;

/**
 * Lato di una riga dello scambio, sempre dal punto di vista di chi PROPONE.
 *
 * <p>
 * Nei DTO si traduce in {@code give} e {@code receive} dal punto di vista di chi guarda.
 */
public enum TradeSide {
	/** Carte che il proposer dà. */
	OFFERED,
	/** Carte che il proposer chiede. */
	REQUESTED
}
