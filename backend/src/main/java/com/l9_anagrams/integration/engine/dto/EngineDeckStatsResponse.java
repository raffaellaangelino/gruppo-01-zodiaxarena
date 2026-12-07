package com.l9_anagrams.integration.engine.dto;

import java.util.List;

/**
 * Risposta di {@code POST /api/deck-stats}: una voce per carta, nell'ordine della richiesta.
 *
 * <p>
 * Le origini hanno già i nomi del contratto ({@code SIGN_BASE}, {@code AIR_ROLL}, {@code PLANET},
 * {@code ELEMENT}, {@code GOD}, {@code ASCENDANT}, {@code HOUSE_I}); {@code delta} è {@code null}
 * solo per {@code AIR_ROLL}.
 */
public record EngineDeckStatsResponse(List<EngineCardStats> cards) {

	public record EngineCardStats(List<EngineStat> atk, List<EngineStat> def) {
	}

	public record EngineStat(String source, Integer delta) {
	}
}
