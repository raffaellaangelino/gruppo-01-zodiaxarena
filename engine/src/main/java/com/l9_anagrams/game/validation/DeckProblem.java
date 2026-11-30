package com.l9_anagrams.game.validation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.game.domain.Element;

/**
 * Una regola violata dal mazzo.
 *
 * @param rule    la regola del regolamento (V2, V3, V4, V8)
 * @param code    il codice stabile del problema, che il frontend traduce per il giocatore
 * @param element l'elemento coinvolto, solo per V8
 * @param planet  il pianeta coinvolto in maiuscolo (es. {@code SOLE}), solo per V4
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DeckProblem(String rule, String code, Element element, String planet) {

	public static DeckProblem of(String rule, String code) {
		return new DeckProblem(rule, code, null, null);
	}

	public static DeckProblem ofElement(String rule, String code, Element element) {
		return new DeckProblem(rule, code, element, null);
	}

	public static DeckProblem ofPlanet(String rule, String code, String planet) {
		return new DeckProblem(rule, code, null, planet);
	}
}
