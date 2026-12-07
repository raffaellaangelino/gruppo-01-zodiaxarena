package com.l9_anagrams.enums;

/** Esito di una partita dal punto di vista di chi guarda (storico §8.1, filtro {@code ?result=}). */
public enum MatchResult {
	WIN,
	LOSS,
	DRAW;

	/** @param challenger {@code true} se chi guarda è lo sfidante (lato A) */
	public static MatchResult of(MatchOutcome outcome, boolean challenger) {
		return switch (outcome) {
			case DRAW -> DRAW;
			case CHALLENGER_WIN -> challenger ? WIN : LOSS;
			case CHALLENGED_WIN -> challenger ? LOSS : WIN;
		};
	}

	/**
	 * Il {@link MatchOutcome} da cercare nel DB per questo esito: serve al filtro dello storico.
	 *
	 * @param challenger {@code true} per lo sfidante, {@code false} per lo sfidato
	 */
	public MatchOutcome outcomeFor(boolean challenger) {
		return switch (this) {
			case DRAW -> MatchOutcome.DRAW;
			case WIN -> challenger ? MatchOutcome.CHALLENGER_WIN : MatchOutcome.CHALLENGED_WIN;
			case LOSS -> challenger ? MatchOutcome.CHALLENGED_WIN : MatchOutcome.CHALLENGER_WIN;
		};
	}
}
