package com.l9_anagrams.game.model;

import java.util.List;

/**
 * Esito di una partita.
 *
 * <p>
 * I valori per giocatore (PV, creature rimaste, difesa residua) sono quelli finali, gli stessi
 * usati dagli spareggi.
 * </p>
 *
 * @param seed                      il seed usato, per rigiocare la partita
 * @param playerACreaturesRemaining carte ancora nel mazzo più quella in gioco
 * @param playerAResidualDefense    DEF della carta in gioco, 0 se non ce n'è una
 * @param tieBreaker                il criterio che ha deciso: {@code PV}, {@code CREATURES_REMAINING},
 *                                  {@code RESIDUAL_DEFENSE} o {@code DRAW}; null se la partita è
 *                                  finita per KO
 * @param log                       tutti gli eventi della partita, in ordine
 */
public record GameResult(
		long seed,
		GameOutcome outcome,
		EndReason reason,
		int playerAPv,
		int playerBPv,
		int roundsPlayed,
		int playerACreaturesRemaining,
		int playerBCreaturesRemaining,
		int playerAResidualDefense,
		int playerBResidualDefense,
		String tieBreaker,
		List<GameEvent> log) {
	public GameResult {
		log = List.copyOf(log);
	}
}