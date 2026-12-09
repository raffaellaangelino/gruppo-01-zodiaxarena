package com.l9_anagrams.integration.engine.dto;

import java.util.List;
import java.util.Optional;

import com.l9_anagrams.enums.God;

/**
 * Corpo di {@code POST /api/deck-stats}: le carte di cui calcolare i bonus fissi.
 *
 * <p>
 * Le carte non devono formare un mazzo valido.
 *
 * @param god il Dio; {@code null} se il giocatore non ha una Fazione
 */
public record EngineDeckStatsRequest(
		God god,
		Optional<EngineGameRequest.EngineAscendant> ascendant,
		List<EngineGameRequest.EngineCard> cards) {
	public EngineDeckStatsRequest {
		ascendant = ascendant == null ? Optional.empty() : ascendant;
		cards = List.copyOf(cards);
	}
}
