package com.l9_anagrams.game.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.l9_anagrams.game.domain.Ascendant;
import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.Element;
import com.l9_anagrams.game.domain.House;
import com.l9_anagrams.game.domain.Planet;
import com.l9_anagrams.game.domain.Sign;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class DeckValidatorTest {
	/** Nomi come arrivano dal catalogo del backend. */
	private static final List<String> PLANETS = List.of(
			"Sole", "Luna", "Marte", "Giove", "Saturno", "Mercurio", "Venere");
	private static final Optional<Ascendant> ASCENDANT = Optional.of(new Ascendant(sign("Leone", Element.FUOCO)));

	private final DeckValidator validator = new DeckValidator();

	@Test
	void validDeckHasNoProblems() {
		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, validCards()));

		assertTrue(result.valid());
		assertEquals(List.of(), result.problems());
	}

	@Test
	void elementBalanceAlwaysContainsAllElements() {
		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, validCards()));

		assertEquals(Map.of(Element.ACQUA, 2, Element.FUOCO, 2, Element.TERRA, 2, Element.ARIA, 1),
				result.elementBalance());
		assertEquals(List.of(Element.values()), List.copyOf(result.elementBalance().keySet()));
	}

	@Test
	void missingAscendantIsV2() {
		DeckValidationResult result = validator.validate(new DeckInput(Optional.empty(), validCards()));

		assertFalse(result.valid());
		assertEquals(List.of(DeckProblem.of("V2", "ASCENDANT_MISSING")), result.problems());
	}

	@Test
	void nullAscendantAndCardsBecomeEmptyDraft() {
		DeckInput deck = new DeckInput(null, null);

		assertTrue(deck.ascendant().isEmpty());
		assertTrue(deck.cards().isEmpty());
	}

	@Test
	void draftWithSixCardsReportsCountAndMissingPlanet() {
		// Manca Venere (ultima carta), che è l'unica ARIA
		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, validCards().subList(0, 6)));

		assertEquals(List.of(
				DeckProblem.of("V3", "CARD_COUNT"),
				DeckProblem.ofPlanet("V4", "PLANET_MISSING", "VENERE"),
				DeckProblem.ofElement("V8", "ELEMENT_MISSING", Element.ARIA)),
				result.problems());
	}

	@Test
	void eightCardsReportCountAndDuplicatePlanet() {
		List<Card> cards = new ArrayList<>(validCards());
		cards.add(card("Ariete", Element.FUOCO, "Sole"));

		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, cards));

		assertEquals(List.of(
				DeckProblem.of("V3", "CARD_COUNT"),
				DeckProblem.ofPlanet("V4", "PLANET_DUPLICATE", "SOLE")),
				result.problems());
	}

	@Test
	void cardInWrongPlanetReportsDuplicateAndMissing() {
		// Due Lune e nessun Sole: 7 carte, quindi V3 è rispettata
		List<Card> cards = new ArrayList<>(validCards());
		cards.set(0, card("Segno 0", Element.ACQUA, "Luna"));

		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, cards));

		assertEquals(List.of(
				DeckProblem.ofPlanet("V4", "PLANET_MISSING", "SOLE"),
				DeckProblem.ofPlanet("V4", "PLANET_DUPLICATE", "LUNA")),
				result.problems());
	}

	@Test
	void duplicateCardIsCoveredByPlanetDuplicate() {
		// V5: la stessa carta due volte ha per forza lo stesso pianeta
		List<Card> cards = new ArrayList<>(validCards());
		cards.set(1, cards.get(0));

		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, cards));

		assertEquals(List.of(
				DeckProblem.ofPlanet("V4", "PLANET_DUPLICATE", "SOLE"),
				DeckProblem.ofPlanet("V4", "PLANET_MISSING", "LUNA")),
				result.problems());
	}

	@Test
	void planetNamesAreComparedIgnoringCaseAndSpaces() {
		List<Card> cards = new ArrayList<>(validCards());
		cards.set(0, card("Segno 0", Element.ACQUA, "  sOLE "));

		assertTrue(validator.validate(new DeckInput(ASCENDANT, cards)).valid());
	}

	@Test
	void elementWithoutCardsIsV8Missing() {
		List<Card> cards = cardsForElements(Element.FUOCO, Element.FUOCO, Element.FUOCO,
				Element.TERRA, Element.TERRA, Element.ACQUA, Element.ACQUA);

		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, cards));

		assertEquals(List.of(DeckProblem.ofElement("V8", "ELEMENT_MISSING", Element.ARIA)), result.problems());
	}

	@Test
	void elementWithMoreThanThreeCardsIsV8Excess() {
		List<Card> cards = cardsForElements(Element.FUOCO, Element.FUOCO, Element.FUOCO, Element.FUOCO,
				Element.TERRA, Element.ACQUA, Element.ARIA);

		DeckValidationResult result = validator.validate(new DeckInput(ASCENDANT, cards));

		assertEquals(List.of(DeckProblem.ofElement("V8", "ELEMENT_EXCESS", Element.FUOCO)), result.problems());
	}

	@Test
	void emptyDraftReportsEveryProblemInFixedOrder() {
		DeckValidationResult result = validator.validate(new DeckInput(Optional.empty(), List.of()));

		List<DeckProblem> expected = new ArrayList<>();
		expected.add(DeckProblem.of("V2", "ASCENDANT_MISSING"));
		expected.add(DeckProblem.of("V3", "CARD_COUNT"));
		for (String planet : DeckValidator.PLANETS) {
			expected.add(DeckProblem.ofPlanet("V4", "PLANET_MISSING", planet));
		}
		for (Element element : Element.values()) {
			expected.add(DeckProblem.ofElement("V8", "ELEMENT_MISSING", element));
		}
		assertFalse(result.valid());
		assertEquals(expected, result.problems());
		assertEquals(Map.of(Element.ACQUA, 0, Element.FUOCO, 0, Element.TERRA, 0, Element.ARIA, 0),
				result.elementBalance());
	}

	@Test
	void problemJsonOmitsNullFields() {
		JsonMapper mapper = JsonMapper.builder().build();

		assertEquals("{\"rule\":\"V2\",\"code\":\"ASCENDANT_MISSING\"}",
				mapper.writeValueAsString(DeckProblem.of("V2", "ASCENDANT_MISSING")));
		assertEquals("{\"rule\":\"V4\",\"code\":\"PLANET_MISSING\",\"planet\":\"SOLE\"}",
				mapper.writeValueAsString(DeckProblem.ofPlanet("V4", "PLANET_MISSING", "SOLE")));
		assertEquals("{\"rule\":\"V8\",\"code\":\"ELEMENT_MISSING\",\"element\":\"ARIA\"}",
				mapper.writeValueAsString(DeckProblem.ofElement("V8", "ELEMENT_MISSING", Element.ARIA)));
	}

	@Test
	void inputJsonWithoutAscendantBecomesEmpty() {
		DeckInput deck = JsonMapper.builder().build().readValue("{\"cards\":[]}", DeckInput.class);

		assertTrue(deck.ascendant().isEmpty());
		assertTrue(deck.cards().isEmpty());
	}

	private static List<Card> validCards() {
		return cardsForElements(Element.ACQUA, Element.ACQUA, Element.FUOCO, Element.FUOCO,
				Element.TERRA, Element.TERRA, Element.ARIA);
	}

	private static List<Card> cardsForElements(Element... elements) {
		List<Card> cards = new ArrayList<>();
		for (int index = 0; index < PLANETS.size(); index++) {
			cards.add(card("Segno " + index, elements[index], PLANETS.get(index)));
		}
		return cards;
	}

	private static Card card(String signName, Element element, String planet) {
		return new Card(sign(signName, element), new Planet(planet, 1, 1), House.I);
	}

	private static Sign sign(String name, Element element) {
		return new Sign(name, element, 5, 5);
	}
}
