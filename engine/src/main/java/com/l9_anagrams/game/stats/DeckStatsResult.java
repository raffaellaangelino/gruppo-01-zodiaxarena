package com.l9_anagrams.game.stats;

import java.util.List;

/**
 * Statistiche effettive delle carte, nello stesso ordine della richiesta.
 *
 * @param cards una voce per carta richiesta
 */
public record DeckStatsResult(List<CardStats> cards) {
	public DeckStatsResult {
		cards = List.copyOf(cards);
	}

	/**
	 * I contributi ad ATK e DEF di una carta, in ordine: base, pianeta, poi le abilità.
	 *
	 * @param atk contributi all'attacco
	 * @param def contributi alla difesa
	 */
	public record CardStats(List<StatContribution> atk, List<StatContribution> def) {
		public CardStats {
			atk = List.copyOf(atk);
			def = List.copyOf(def);
		}
	}

	/**
	 * Un contributo. delta è null solo per {@link StatSource#AIR_ROLL}: il valore si conosce
	 * solo in partita.
	 */
	public record StatContribution(StatSource source, Integer delta) {
	}
}
