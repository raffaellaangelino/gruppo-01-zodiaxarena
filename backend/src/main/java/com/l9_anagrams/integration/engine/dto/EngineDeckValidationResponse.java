package com.l9_anagrams.integration.engine.dto;

import java.util.List;
import java.util.Map;

/** Risposta di {@code POST /api/validate-deck}, così come la manda l'engine (elementi in italiano). */
public record EngineDeckValidationResponse(
		boolean valid,
		List<EngineDeckProblem> problems,
		Map<EngineElement, Integer> elementBalance) {

	/** {@code element} c'è solo per V8, {@code planet} (ad esempio {@code SOLE}) solo per V4. */
	public record EngineDeckProblem(String rule, String code, EngineElement element, String planet) {
	}
}
