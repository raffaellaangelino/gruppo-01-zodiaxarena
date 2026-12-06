package com.l9_anagrams.game.engine;

import java.util.ArrayList;
import java.util.List;

import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.Element;
import com.l9_anagrams.game.domain.God;
import com.l9_anagrams.game.domain.Player;
import com.l9_anagrams.game.domain.PlayerSide;
import com.l9_anagrams.game.stats.DeckStatsInput;
import com.l9_anagrams.game.stats.DeckStatsResult;
import com.l9_anagrams.game.stats.DeckStatsResult.CardStats;
import com.l9_anagrams.game.stats.DeckStatsResult.StatContribution;
import com.l9_anagrams.game.stats.StatSource;

/**
 * Statistiche effettive di una carta nel mazzo: i bonus fissi che riceve in ogni partita.
 *
 * <p>
 * Non ripete le regole: usa le stesse abilità della partita ({@link RuleAbilities}) e registra
 * cosa aggiunge ciascuna quando la carta entra in gioco (DEF) e quando attacca (ATK).
 * L'attacco si simula contro la carta stessa: un elemento non batte mai sé stesso, quindi il
 * vantaggio di elemento, che dipende dall'avversario, non compare. Il tiro dei segni d'Aria
 * si conosce solo in partita ({@link StatSource#AIR_ROLL}, senza valore).
 * </p>
 */
public class DeckStatsCalculator {
	private static final int STARTING_PV = 10;

	/** Le abilità che cambiano ATK o DEF, ognuna con la sua origine nel contratto. */
	private static final List<TaggedAbility> ABILITIES = List.of(
			new TaggedAbility(StatSource.ELEMENT, new RuleAbilities.ElementAbility()),
			new TaggedAbility(StatSource.GOD, new RuleAbilities.GodAbility()),
			new TaggedAbility(StatSource.ASCENDANT, new RuleAbilities.AscendantAbility()),
			new TaggedAbility(StatSource.HOUSE_I, new RuleAbilities.HouseOneAbility()));

	/** @return una voce per carta, nell'ordine della richiesta */
	public DeckStatsResult calculate(DeckStatsInput input) {
		boolean hasGod = input.god() != null;
		// Player vuole sempre un Dio: senza Fazione se ne usa uno qualsiasi e si salta il suo bonus
		Player player = new Player(hasGod ? input.god() : God.values()[0], input.ascendant(), input.cards());
		List<CardStats> cards = input.cards().stream()
				.map(card -> statsOf(player, hasGod, card))
				.toList();
		return new DeckStatsResult(cards);
	}

	private CardStats statsOf(Player player, boolean hasGod, Card card) {
		List<StatContribution> atk = new ArrayList<>();
		List<StatContribution> def = new ArrayList<>();

		if (card.sign().element() == Element.ARIA) {
			atk.add(new StatContribution(StatSource.AIR_ROLL, null));
			def.add(new StatContribution(StatSource.AIR_ROLL, null));
		} else {
			atk.add(new StatContribution(StatSource.SIGN_BASE, card.sign().attack()));
			def.add(new StatContribution(StatSource.SIGN_BASE, card.sign().defense()));
		}
		atk.add(new StatContribution(StatSource.PLANET, card.planet().attackBonus()));
		def.add(new StatContribution(StatSource.PLANET, card.planet().defenseBonus()));

		for (TaggedAbility tagged : ABILITIES) {
			if (tagged.source() == StatSource.GOD && !hasGod) {
				continue;
			}
			// Un contesto nuovo per ogni abilità: così ogni contributo ha la sua origine
			Ability.EnteredPlayContext entered = new Ability.EnteredPlayContext(PlayerSide.A, player, card, 0, 0);
			tagged.ability().onEnteredPlay(entered);
			entered.attackBonuses().forEach(bonus -> atk.add(contribution(tagged.source(), bonus)));
			entered.defenseBonuses().forEach(bonus -> def.add(contribution(tagged.source(), bonus)));

			Ability.AttackContext attack = new Ability.AttackContext(PlayerSide.A, player, card, card, 1,
					STARTING_PV, STARTING_PV);
			tagged.ability().onAttacking(attack);
			attack.contributions().forEach(bonus -> atk.add(contribution(tagged.source(), bonus)));
		}
		return new CardStats(atk, def);
	}

	private static StatContribution contribution(StatSource source, Ability.Contribution bonus) {
		return new StatContribution(source, bonus.amount());
	}

	private record TaggedAbility(StatSource source, Ability ability) {
	}
}
