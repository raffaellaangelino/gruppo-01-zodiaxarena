package com.l9_anagrams.game.validation;

import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.Element;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Regole di gioco del mazzo. Raccoglie tutti i problemi invece di fermarsi al primo,
 * così una bozza riceve l'elenco completo di cosa correggere.
 *
 * <p>
 * Regole controllate:
 * </p>
 * <ul>
 * <li>V2: esattamente 1 Ascendente ({@code ASCENDANT_MISSING});</li>
 * <li>V3: esattamente 7 carte di gioco ({@code CARD_COUNT});</li>
 * <li>V4: esattamente 1 carta per pianeta ({@code PLANET_MISSING}, {@code PLANET_DUPLICATE}).
 * Copre anche V5: due carte uguali hanno lo stesso pianeta;</li>
 * <li>V8: da 1 a 3 carte per elemento ({@code ELEMENT_MISSING}, {@code ELEMENT_EXCESS}).</li>
 * </ul>
 * <p>
 * V1 (Dio) e V6 (possesso) non riguardano il mazzo in sé e le controlla il backend. V7 (validità
 * della carta) è garantita dal catalogo: le carte arrivano dal database.
 * </p>
 */
public class DeckValidator {
	public static final int DECK_SIZE = 7;
	public static final int MIN_PER_ELEMENT = 1;
	public static final int MAX_PER_ELEMENT = 3;
	/** I 7 pianeti nell'ordine del regolamento, come le chiavi degli slot del contratto. */
	public static final List<String> PLANETS = List.of(
			"SOLE", "LUNA", "MARTE", "GIOVE", "SATURNO", "MERCURIO", "VENERE");

	/** Non lancia eccezioni per un mazzo non valido: ogni regola violata diventa un problema. */
	public DeckValidationResult validate(DeckInput deck) {
		List<DeckProblem> problems = new ArrayList<>();

		if (deck.ascendant().isEmpty()) {
			problems.add(DeckProblem.of("V2", "ASCENDANT_MISSING"));
		}

		if (deck.cards().size() != DECK_SIZE) {
			problems.add(DeckProblem.of("V3", "CARD_COUNT"));
		}

		Map<String, Integer> planetCounts = new HashMap<>();
		for (Card card : deck.cards()) {
			String planet = planetKey(card);
			planetCounts.put(planet, planetCounts.getOrDefault(planet, 0) + 1);
		}
		for (String planet : PLANETS) {
			int count = planetCounts.getOrDefault(planet, 0);
			if (count == 0) {
				problems.add(DeckProblem.ofPlanet("V4", "PLANET_MISSING", planet));
			} else if (count > 1) {
				problems.add(DeckProblem.ofPlanet("V4", "PLANET_DUPLICATE", planet));
			}
		}

		Map<Element, Integer> elementBalance = elementBalance(deck);
		for (Map.Entry<Element, Integer> entry : elementBalance.entrySet()) {
			if (entry.getValue() < MIN_PER_ELEMENT) {
				problems.add(DeckProblem.ofElement("V8", "ELEMENT_MISSING", entry.getKey()));
			} else if (entry.getValue() > MAX_PER_ELEMENT) {
				problems.add(DeckProblem.ofElement("V8", "ELEMENT_EXCESS", entry.getKey()));
			}
		}

		return new DeckValidationResult(problems.isEmpty(), problems, elementBalance);
	}

	/** Carte di gioco per elemento, con tutti gli elementi (anche a 0) in ordine fisso. */
	private static Map<Element, Integer> elementBalance(DeckInput deck) {
		Map<Element, Integer> balance = new EnumMap<>(Element.class);
		for (Element element : Element.values()) {
			balance.put(element, 0);
		}
		for (Card card : deck.cards()) {
			Element element = card.sign().element();
			balance.put(element, balance.get(element) + 1);
		}
		return balance;
	}

	/** Il backend manda il nome del pianeta dal catalogo (es. "Sole"): si confronta in maiuscolo. */
	private static String planetKey(Card card) {
		return card.planet().name().trim().toUpperCase(Locale.ROOT);
	}
}
