package com.l9_anagrams.integration.engine.dto;

import java.util.List;
import java.util.Map;

/** Risposta di POST /api/validate-deck, così come la manda l'engine (elementi in italiano). */
public record EngineDeckValidationResponse(
		boolean valid,
		List<EngineDeckProblem> problems,
		Map<EngineElement, Integer> elementBalance) {

	/** element è presente solo per V8, planet (es. "SOLE") solo per V4. */
	public record EngineDeckProblem(String rule, String code, EngineElement element, String planet) {
	}
}
