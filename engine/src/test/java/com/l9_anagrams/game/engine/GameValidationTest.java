package com.l9_anagrams.game.engine;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.l9_anagrams.game.domain.Ascendant;
import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.Element;
import com.l9_anagrams.game.domain.God;
import com.l9_anagrams.game.domain.House;
import com.l9_anagrams.game.domain.Planet;
import com.l9_anagrams.game.domain.Player;
import com.l9_anagrams.game.domain.Sign;
import com.l9_anagrams.game.exception.DeckOwner;
import com.l9_anagrams.game.exception.GlobalExceptionHandler;
import com.l9_anagrams.game.exception.IllegalDeckException;
import com.l9_anagrams.game.model.GameInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import tools.jackson.databind.json.JsonMapper;

class GameValidationTest {
	private static final List<String> PLANETS = List.of(
			"Sole", "Marte", "Luna", "Giove", "Saturno", "Mercurio", "Venere");

	@Test
	void acceptsAValidDeckWithAscendant() {
		assertDoesNotThrow(() -> new Game(input(validPlayer(validCards()))).play());
	}

	@Test
	void rejectsDeckWithoutAscendant() {
		IllegalDeckException error = assertInvalid(new Player(God.ERA, Optional.empty(), validCards()));
		assertEquals("PLAYER1 has an invalid deck: V2 ASCENDANT_MISSING", error.getMessage());

		IllegalDeckException nullAscendant = assertInvalid(new Player(God.ERA, null, validCards()));
		assertTrue(nullAscendant.getMessage().contains("V2 ASCENDANT_MISSING"));
	}

	@Test
	void reportsEveryProblemOfTheDeck() {
		IllegalDeckException error = assertInvalid(new Player(God.ERA, Optional.empty(), validCards().subList(0, 6)));

		assertEquals("PLAYER1 has an invalid deck: V2 ASCENDANT_MISSING, V3 CARD_COUNT, "
				+ "V4 PLANET_MISSING VENERE, V8 ELEMENT_MISSING ARIA", error.getMessage());
	}

	@Test
	void missingOptionalFieldsInJsonBecomeEmpty() throws Exception {
		String json = """
				{"player1":{"god":"ERA","cards":[]},"player2":{"god":"ERA","cards":[]}}
				""";

		GameInput input = JsonMapper.builder().build().readValue(json, GameInput.class);

		assertTrue(input.seed().isEmpty());
		assertTrue(input.player1().ascendant().isEmpty());
		assertTrue(input.player2().ascendant().isEmpty());
	}

	@Test
	void rejectsDecksThatDoNotContainExactlySevenCards() {
		List<Card> cards = validCards();
		IllegalDeckException error = assertInvalid(validPlayer(cards.subList(0, 6)));

		assertTrue(error.getMessage().contains("V3 CARD_COUNT"));
		assertEquals(DeckOwner.PLAYER1, error.deckOwner());
	}

	@Test
	void rejectsMissingOrRepeatedPlanet() {
		List<Card> cards = new ArrayList<>(validCards());
		cards.set(6, new Card(cards.get(6).sign(), cards.get(0).planet(), House.I));
		IllegalDeckException error = assertInvalid(validPlayer(cards));

		assertTrue(error.getMessage().contains("V4 PLANET_DUPLICATE SOLE"));
		assertTrue(error.getMessage().contains("V4 PLANET_MISSING VENERE"));
	}

	@Test
	void requiresAtLeastOneCardForEveryElement() {
		List<Card> cards = cardsForElements(Element.FUOCO, Element.FUOCO, Element.FUOCO,
				Element.TERRA, Element.TERRA, Element.ACQUA, Element.ACQUA);
		IllegalDeckException error = assertInvalid(validPlayer(cards));

		assertTrue(error.getMessage().contains("V8 ELEMENT_MISSING ARIA"));
	}

	@Test
	void rejectsMoreThanThreeCardsForAnElement() {
		List<Card> cards = cardsForElements(Element.FUOCO, Element.FUOCO, Element.FUOCO, Element.FUOCO,
				Element.TERRA, Element.ACQUA, Element.ARIA);
		IllegalDeckException error = assertInvalid(validPlayer(cards));

		assertTrue(error.getMessage().contains("V8 ELEMENT_EXCESS FUOCO"));
	}

	private static IllegalDeckException assertInvalid(Player player) {
		return assertThrows(IllegalDeckException.class,
				() -> new Game(input(player)).play());
	}

	@Test
	void identifiesPlayerTwoWhenItsDeckIsInvalid() {
		Player validPlayer = validPlayer(validCards());
		Player invalidPlayer = validPlayer(validCards().subList(0, 6));
		GameInput input = new GameInput(validPlayer, invalidPlayer, Optional.of(1L));

		IllegalDeckException error = assertThrows(IllegalDeckException.class, () -> new Game(input).play());

		assertEquals(DeckOwner.PLAYER2, error.deckOwner());
	}

	@Test
	void adviceReturnsBadRequestAndDeckOwner() {
		IllegalDeckException exception = new IllegalDeckException(DeckOwner.PLAYER2, "PLAYER2 has an invalid deck");

		var response = new GlobalExceptionHandler().handleIllegalDeck(exception);

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(DeckOwner.PLAYER2, response.getBody().player());
		assertEquals(exception.getMessage(), response.getBody().message());
	}

	private static GameInput input(Player playerA) {
		return new GameInput(playerA, validPlayer(validCards()), Optional.of(1L));
	}

	/** Giocatore con Ascendente: il mazzo dipende solo dalle carte passate. */
	private static Player validPlayer(List<Card> cards) {
		return new Player(God.ERA, Optional.of(new Ascendant(sign("Leone", Element.FUOCO))), cards);
	}

	private static List<Card> validCards() {
		return cardsForElements(Element.ACQUA, Element.ACQUA, Element.FUOCO, Element.FUOCO,
				Element.TERRA, Element.TERRA, Element.ARIA);
	}

	private static List<Card> cardsForElements(Element... elements) {
		List<Card> cards = new ArrayList<>();
		for (int index = 0; index < PLANETS.size(); index++) {
			cards.add(new Card(sign("Segno " + index, elements[index]),
					new Planet(PLANETS.get(index), 0, 0), House.I));
		}
		return cards;
	}

	private static Sign sign(String name, Element element) {
		return new Sign(name, element, 10, 10);
	}
}