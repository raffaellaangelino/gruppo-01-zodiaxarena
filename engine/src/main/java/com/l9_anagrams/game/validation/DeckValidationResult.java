package com.l9_anagrams.game.validation;

import com.l9_anagrams.game.domain.Element;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Esito della validazione di un mazzo.
 *
 * @param valid          true se non ci sono problemi
 * @param problems       tutte le regole violate, in ordine fisso (per regola, poi per pianeta o elemento)
 * @param elementBalance numero di carte di gioco per elemento, sempre con tutti e 4 gli elementi
 */
public record DeckValidationResult(boolean valid, List<DeckProblem> problems, Map<Element, Integer> elementBalance) {
	public DeckValidationResult {
		problems = List.copyOf(problems);
		elementBalance = Collections.unmodifiableMap(new EnumMap<>(elementBalance));
	}
}
