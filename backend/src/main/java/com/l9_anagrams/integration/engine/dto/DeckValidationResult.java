package com.l9_anagrams.integration.engine.dto;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.l9_anagrams.entity.SignType;

/**
 * Esito ufficiale della validazione di un mazzo, calcolato dall'engine e tradotto nel
 * vocabolario del backend.
 *
 * @param valid          {@code true} se il mazzo rispetta le regole di gioco
 * @param problems       le regole violate, nell'ordine dato dall'engine
 * @param elementBalance carte di gioco per elemento, con tutti e 4 gli elementi
 */
public record DeckValidationResult(boolean valid, List<DeckRuleProblem> problems,
		Map<SignType, Integer> elementBalance) {
	public DeckValidationResult {
		problems = List.copyOf(problems);
		Map<SignType, Integer> ordered = new EnumMap<>(SignType.class);
		ordered.putAll(elementBalance);
		elementBalance = Collections.unmodifiableMap(ordered);
	}

	/**
	 * Una regola violata.
	 *
	 * @param rule    la regola violata, ad esempio {@code V8}
	 * @param element l'elemento coinvolto, solo per V8
	 * @param planet  il pianeta coinvolto in maiuscolo (ad esempio {@code SOLE}), solo per V4
	 */
	public record DeckRuleProblem(String rule, String code, SignType element, String planet) {
	}
}
