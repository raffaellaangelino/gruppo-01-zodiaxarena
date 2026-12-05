package com.l9_anagrams.integration.engine.dto;

import java.util.List;
import java.util.Optional;

import com.l9_anagrams.enums.God;

/**
 * Corpo di POST /api/deck-stats: le carte di cui calcolare i bonus fissi, con il Dio (null se il
 * giocatore non ha una Fazione) e l'Ascendente. Le carte non devono formare un mazzo valido.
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
