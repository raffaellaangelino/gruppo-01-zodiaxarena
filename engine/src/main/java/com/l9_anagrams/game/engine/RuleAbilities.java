package com.l9_anagrams.game.engine;

import com.l9_anagrams.game.domain.Element;
import com.l9_anagrams.game.domain.God;
import com.l9_anagrams.game.domain.House;

/**
 * Le abilità del regolamento, sempre attive in ogni partita. Le usa anche {@link DeckStatsCalculator}
 * per calcolare le statistiche delle carte nel mazzo, così le regole sono scritte una volta sola.
 */
final class RuleAbilities {
	private RuleAbilities() {
	}

	/** Acqua +1 DEF, Fuoco +1 ATK, +1 ATK contro l'elemento che si batte ({@link Element#beats}). */
	static final class ElementAbility implements Ability {
		@Override
		public void onEnteredPlay(EnteredPlayContext event) {
			if (event.card().sign().element() == Element.ACQUA) {
				event.addDefense(1, "Acqua");
			}
		}

		@Override
		public void onAttacking(AttackContext event) {
			Element attacker = event.attacker().sign().element();
			if (attacker == Element.FUOCO) {
				event.add(1, "Fuoco");
			}
			if (attacker.beats(event.defender().sign().element())) {
				event.add(1, "vantaggio elemento");
			}
		}
	}

	/** Bonus del Dio sulle carte del suo elemento: vedi {@link God}. */
	static final class GodAbility implements Ability {
		@Override
		public void onEnteredPlay(EnteredPlayContext event) {
			if (event.player().god().element() != event.card().sign().element()) {
				return;
			}
			switch (event.player().god()) {
				case POSEIDONE -> event.addDefense(3, "Poseidone");
				case DEMETRA, ERA -> event.addDefense(1, event.player().god().name());
				default -> {
				}
			}
		}

		@Override
		public void onAttacking(AttackContext event) {
			God god = event.attackerPlayer().god();
			if (god.element() != event.attacker().sign().element()) {
				return;
			}
			switch (god) {
				case EFESTO -> event.add(2, "Efesto");
				case DEMETRA, ERA -> event.add(1, god.name());
				default -> {
				}
			}
		}
	}

	/** +1 ATK alle carte dello stesso segno dell'Ascendente. */
	static final class AscendantAbility implements Ability {
		@Override
		public void onAttacking(AttackContext event) {
			event.attackerPlayer().ascendant()
					.filter(ascendant -> event.attacker().sign().name()
							.equalsIgnoreCase(ascendant.sign().name()))
					.ifPresent(ascendant -> event.add(1, "Ascendente"));
		}
	}

	/** Casa I: +2 DEF quando la carta entra in gioco. */
	static final class HouseOneAbility implements Ability {
		@Override
		public void onEnteredPlay(EnteredPlayContext event) {
			if (event.card().house() == House.I) {
				event.addDefense(2, "Casa I");
			}
		}
	}

	/** Terra: quando una carta di Terra è sconfitta, il danno ai PV si riduce di 1. */
	static final class EarthDamageAbility implements Ability {
		@Override
		public void onPvDamage(PvDamageContext event) {
			if (event.defeatedCard().sign().element() == Element.TERRA) {
				event.reduceDamage(1, "Terra");
			}
		}
	}
}