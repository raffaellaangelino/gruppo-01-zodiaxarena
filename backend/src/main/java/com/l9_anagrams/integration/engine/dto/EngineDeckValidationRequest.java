package com.l9_anagrams.integration.engine.dto;

import java.util.List;
import java.util.Optional;

/** Corpo di {@code POST /api/validate-deck}: il mazzo senza Dio, nel vocabolario dell'engine. */
public record EngineDeckValidationRequest(
		Optional<EngineGameRequest.EngineAscendant> ascendant,
		List<EngineGameRequest.EngineCard> cards) {
	public EngineDeckValidationRequest {
		ascendant = ascendant == null ? Optional.empty() : ascendant;
		cards = List.copyOf(cards);
	}
}
