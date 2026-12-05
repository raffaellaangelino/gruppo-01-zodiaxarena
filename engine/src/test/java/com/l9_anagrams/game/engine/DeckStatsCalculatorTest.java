package com.l9_anagrams.game.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.game.domain.Ascendant;
import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.Element;
import com.l9_anagrams.game.domain.God;
import com.l9_anagrams.game.domain.House;
import com.l9_anagrams.game.domain.Planet;
import com.l9_anagrams.game.domain.Sign;
import com.l9_anagrams.game.stats.DeckStatsInput;
import com.l9_anagrams.game.stats.DeckStatsResult;
import com.l9_anagrams.game.stats.DeckStatsResult.CardStats;
import com.l9_anagrams.game.stats.DeckStatsResult.StatContribution;
import com.l9_anagrams.game.stats.StatSource;

class DeckStatsCalculatorTest {

	private static final Card SOLE_LEONE = new Card(
			new Sign("Leone", Element.FUOCO, 12, 8), new Planet("Sole", 9, 8), House.I);
	private static final Card LUNA_CANCRO = new Card(
			new Sign("Cancro", Element.ACQUA, 7, 13), new Planet("Luna", 5, 6), House.I);
	private static final Card VENERE_GEMELLI = new Card(
			new Sign("Gemelli", Element.ARIA, 10, 10), new Planet("Venere", 0, 2), House.I);
	private static final Card MARTE_TORO = new Card(
			new Sign("Toro", Element.TERRA, 8, 12), new Planet("Marte", 7, 4), House.I);

	private final DeckStatsCalculator calculator = new DeckStatsCalculator();

	@Test
	void fireCardWithItsGodAndAscendantGetsEveryFixedBonus() {
		CardStats stats = single(God.EFESTO, ascendant("Leone", Element.FUOCO), SOLE_LEONE);

		assertEquals(List.of(
				c(StatSource.SIGN_BASE, 12),
				c(StatSource.PLANET, 9),
				c(StatSource.ELEMENT, 1),
				c(StatSource.GOD, 2),
				c(StatSource.ASCENDANT, 1)), stats.atk());
		assertEquals(List.of(
				c(StatSource.SIGN_BASE, 8),
				c(StatSource.PLANET, 8),
				c(StatSource.HOUSE_I, 2)), stats.def());
	}

	@Test
	void waterCardGetsDefenceFromElementAndPoseidone() {
		CardStats stats = single(God.POSEIDONE, Optional.empty(), LUNA_CANCRO);

		assertEquals(List.of(c(StatSource.SIGN_BASE, 7), c(StatSource.PLANET, 5)), stats.atk());
		assertEquals(List.of(
				c(StatSource.SIGN_BASE, 13),
				c(StatSource.PLANET, 6),
				c(StatSource.ELEMENT, 1),
				c(StatSource.GOD, 3),
				c(StatSource.HOUSE_I, 2)), stats.def());
	}

	@Test
	void airCardHasARollInsteadOfTheSignBase() {
		CardStats stats = single(God.ERA, Optional.empty(), VENERE_GEMELLI);

		assertEquals(List.of(
				c(StatSource.AIR_ROLL, null),
				c(StatSource.PLANET, 0),
				c(StatSource.GOD, 1)), stats.atk());
		assertEquals(List.of(
				c(StatSource.AIR_ROLL, null),
				c(StatSource.PLANET, 2),
				c(StatSource.GOD, 1),
				c(StatSource.HOUSE_I, 2)), stats.def());
	}

	@Test
	void godOfAnotherElementAndAscendantOfAnotherSignGiveNothing() {
		CardStats stats = single(God.POSEIDONE, ascendant("Leone", Element.FUOCO), MARTE_TORO);

		assertEquals(List.of(c(StatSource.SIGN_BASE, 8), c(StatSource.PLANET, 7)), stats.atk());
		assertEquals(List.of(
				c(StatSource.SIGN_BASE, 12),
				c(StatSource.PLANET, 4),
				c(StatSource.HOUSE_I, 2)), stats.def());
	}

	@Test
	void withoutGodThereIsNoGodBonus() {
		CardStats stats = single(null, Optional.empty(), SOLE_LEONE);

		assertEquals(List.of(
				c(StatSource.SIGN_BASE, 12),
				c(StatSource.PLANET, 9),
				c(StatSource.ELEMENT, 1)), stats.atk());
	}

	@Test
	void cardsComeBackInRequestOrderEvenIfTheyAreNotAValidDeck() {
		DeckStatsResult result = calculator.calculate(new DeckStatsInput(God.EFESTO, Optional.empty(),
				List.of(LUNA_CANCRO, SOLE_LEONE, SOLE_LEONE)));

		assertEquals(3, result.cards().size());
		assertEquals(c(StatSource.SIGN_BASE, 7), result.cards().get(0).atk().get(0));
		assertEquals(c(StatSource.SIGN_BASE, 12), result.cards().get(1).atk().get(0));
		assertEquals(result.cards().get(1), result.cards().get(2));
	}

	private CardStats single(God god, Optional<Ascendant> ascendant, Card card) {
		return calculator.calculate(new DeckStatsInput(god, ascendant, List.of(card))).cards().get(0);
	}

	private static Optional<Ascendant> ascendant(String sign, Element element) {
		return Optional.of(new Ascendant(new Sign(sign, element, 10, 10)));
	}

	private static StatContribution c(StatSource source, Integer delta) {
		return new StatContribution(source, delta);
	}
}
