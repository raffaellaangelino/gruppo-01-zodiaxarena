package com.l9_anagrams.integration.engine.dto;

import java.util.List;

/**
 * Risposta di POST /api/deck-stats: una voce per carta, nell'ordine della richiesta.
 * Le origini hanno già i nomi del contratto (SIGN_BASE, AIR_ROLL, PLANET, ELEMENT, GOD, ASCENDANT,
 * HOUSE_I); delta è null solo per AIR_ROLL.
 */
public record EngineDeckStatsResponse(List<EngineCardStats> cards) {

	public record EngineCardStats(List<EngineStat> atk, List<EngineStat> def) {
	}

	public record EngineStat(String source, Integer delta) {
	}
}
