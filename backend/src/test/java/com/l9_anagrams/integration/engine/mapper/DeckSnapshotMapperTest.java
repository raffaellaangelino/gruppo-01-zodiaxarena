package com.l9_anagrams.integration.engine.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.House;
import com.l9_anagrams.integration.engine.dto.CreatureCardSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;

class DeckSnapshotMapperTest {
	private final DeckSnapshotMapper mapper = new DeckSnapshotMapper();

	@Test
	void mapsAscendantAndCreaturesOrderedByCopyId() {
		Deck deck = new Deck();
		deck.setAscendant(copy(10L, new CardDefinition(sign("Gemelli", SignType.AIR), "asc")));
		deck.getPlayerCards().add(copy(3L, creature("Cancro", SignType.WATER, "Luna")));
		deck.getPlayerCards().add(copy(1L, creature("Ariete", SignType.FIRE, "Sole")));

		DeckSnapshot snapshot = mapper.toSnapshot(deck);

		assertEquals("Gemelli", snapshot.ascendant().orElseThrow().sign().name());
		assertEquals(SignType.AIR, snapshot.ascendant().orElseThrow().sign().element());
		List<CreatureCardSnapshot> cards = snapshot.cards();
		assertEquals(List.of("Sole", "Luna"), cards.stream().map(card -> card.planet().name()).toList());
		CreatureCardSnapshot sole = cards.get(0);
		assertEquals("Ariete", sole.sign().name());
		assertEquals(SignType.FIRE, sole.sign().element());
		assertEquals(13, sole.sign().attack());
		assertEquals(7, sole.sign().defense());
		assertEquals(9, sole.planet().attackBonus());
		assertEquals(8, sole.planet().defenseBonus());
		assertEquals(House.I, sole.house());
	}

	@Test
	void draftWithoutAscendantOrCardsIsEmpty() {
		DeckSnapshot snapshot = mapper.toSnapshot(new Deck());

		assertTrue(snapshot.ascendant().isEmpty());
		assertTrue(snapshot.cards().isEmpty());
	}

	@Test
	void nonCreatureAmongPlayCardsIsLeftOut() {
		// Mazzo salvato in passato con un Ascendente tra le carte di gioco
		Deck deck = new Deck();
		deck.getPlayerCards().add(copy(1L, creature("Ariete", SignType.FIRE, "Sole")));
		deck.getPlayerCards().add(copy(2L, new CardDefinition(sign("Leone", SignType.FIRE), "asc")));

		DeckSnapshot snapshot = mapper.toSnapshot(deck);

		assertEquals(1, snapshot.cards().size());
		assertEquals("Ariete", snapshot.cards().get(0).sign().name());
	}

	private static PlayerCard copy(Long id, CardDefinition definition) {
		PlayerCard card = new PlayerCard();
		card.setId(id);
		card.setCardDefinition(definition);
		return card;
	}

	private static CardDefinition creature(String sign, SignType type, String planet) {
		return new CardDefinition(sign(sign, type), new Planet(planet, PlanetTier.COMMON, 8, 9), "img");
	}

	/** Attenzione all'ordine del costruttore dell'entity: (name, type, def, atk). */
	private static Sign sign(String name, SignType type) {
		return new Sign(name, type, 7, 13);
	}
}
