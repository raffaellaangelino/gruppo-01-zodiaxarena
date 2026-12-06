package com.l9_anagrams.game.engine;

import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.Player;
import com.l9_anagrams.game.domain.PlayerSide;
import com.l9_anagrams.game.model.GameInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Un'abilità che reagisce agli eventi della partita. Ogni metodo ha un'implementazione vuota:
 * si ridefiniscono solo gli eventi che servono.
 *
 * <p>
 * In un round gli eventi arrivano in quest'ordine: {@code onRoundStart}, {@code onAttacking}
 * (prima A, poi B), {@code onDamageTaken}, {@code onCardDefeated}, {@code onPvDamage}.
 * {@code onEnteredPlay} arriva quando una carta viene pescata, {@code onMatchStart} una volta prima
 * del mescolamento. Ogni modifica si registra con la sua origine, che finisce nel log.
 * </p>
 */
public interface Ability {
	/** Una volta, prima di mescolare i mazzi. */
	default void onMatchStart(MatchStartContext event) {
	}

	/** Una carta entra in gioco: bonus fissi ad ATK e DEF, che valgono finché resta in gioco. */
	default void onEnteredPlay(EnteredPlayContext event) {
	}

	/** Inizio di un round, con le due carte in gioco. Solo lettura. */
	default void onRoundStart(RoundStartContext event) {
	}

	/** Una sola carta è stata sconfitta: si può ridurre il danno ai PV del suo giocatore. */
	default void onPvDamage(PvDamageContext event) {
	}

	/** Una carta attacca: bonus ATK validi solo per questo attacco. */
	default void onAttacking(AttackContext event) {
	}

	/** Una carta subisce l'attacco: si può ridurre il danno alla sua DEF. */
	default void onDamageTaken(DamageTakenContext event) {
	}

	/** Una carta è arrivata a DEF 0 o meno ed esce dal gioco. Solo lettura. */
	default void onCardDefeated(CardDefeatedContext event) {
	}

	/** @param seed il seed della partita, già scelto anche se non era nella richiesta */
	record MatchStartContext(GameInput input, long seed) {
	}

	/**
	 * Una carta che entra in gioco. Parte da ATK e DEF base (del segno o tirati per l'Aria); i bonus
	 * del pianeta e delle abilità si aggiungono con {@link #addAttack} e {@link #addDefense}.
	 */
	final class EnteredPlayContext {
		private final PlayerSide side;
		private final Player player;
		private final Card card;
		private final int baseAttack;
		private final int baseDefense;
		private int attack;
		private int defense;
		private final List<Contribution> attackBonuses = new ArrayList<>();
		private final List<Contribution> defenseBonuses = new ArrayList<>();

		public EnteredPlayContext(PlayerSide side, Player player, Card card, int baseAttack, int baseDefense) {
			this.side = Objects.requireNonNull(side);
			this.player = Objects.requireNonNull(player);
			this.card = Objects.requireNonNull(card);
			this.baseAttack = baseAttack;
			this.baseDefense = baseDefense;
			this.attack = baseAttack;
			this.defense = baseDefense;
		}

		public PlayerSide side() {
			return side;
		}

		public Player player() {
			return player;
		}

		public Card card() {
			return card;
		}

		public int baseAttack() {
			return baseAttack;
		}

		public int baseDefense() {
			return baseDefense;
		}

		public int attack() {
			return attack;
		}

		public int defense() {
			return defense;
		}

		/** I bonus ATK aggiunti, senza il valore base. La partita li ripete a ogni attacco. */
		public List<Contribution> attackBonuses() {
			return List.copyOf(attackBonuses);
		}

		/** I bonus DEF aggiunti, senza il valore base. */
		public List<Contribution> defenseBonuses() {
			return List.copyOf(defenseBonuses);
		}

		/** @param source l'origine nel log, ad esempio "Fuoco" o "planet Sole" */
		public void addAttack(int amount, String source) {
			attack += amount;
			attackBonuses.add(new Contribution(amount, source));
		}

		/** @param source l'origine nel log, ad esempio "Casa I" */
		public void addDefense(int amount, String source) {
			defense += amount;
			defenseBonuses.add(new Contribution(amount, source));
		}
	}

	/** Lo stato all'inizio di un round: PV dei giocatori e carte in gioco. */
	final class RoundStartContext {
		private final int round;
		private final int playerAPv;
		private final int playerBPv;
		private final Card playerACard;
		private final Card playerBCard;

		public RoundStartContext(int round, int playerAPv, int playerBPv, Card playerACard, Card playerBCard) {
			this.round = round;
			this.playerAPv = playerAPv;
			this.playerBPv = playerBPv;
			this.playerACard = playerACard;
			this.playerBCard = playerBCard;
		}

		public int round() {
			return round;
		}

		public int playerAPv() {
			return playerAPv;
		}

		public int playerBPv() {
			return playerBPv;
		}

		public Card playerACard() {
			return playerACard;
		}

		public Card playerBCard() {
			return playerBCard;
		}
	}

	/**
	 * L'attacco di una carta. La partita aggiunge l'ATK base e i bonus di entrata in gioco, poi le
	 * abilità aggiungono i loro con {@link #add}.
	 */
	final class AttackContext {
		private final PlayerSide attackerSide;
		private final Player attackerPlayer;
		private final Card attacker;
		private final Card defender;
		private final int round;
		private final int attackerPv;
		private final int defenderPv;
		private final List<Contribution> contributions = new ArrayList<>();

		public AttackContext(PlayerSide attackerSide, Player attackerPlayer, Card attacker, Card defender,
				int round,
				int attackerPv, int defenderPv) {
			this.attackerSide = attackerSide;
			this.attackerPlayer = attackerPlayer;
			this.attacker = attacker;
			this.defender = defender;
			this.round = round;
			this.attackerPv = attackerPv;
			this.defenderPv = defenderPv;
		}

		public PlayerSide attackerSide() {
			return attackerSide;
		}

		public Player attackerPlayer() {
			return attackerPlayer;
		}

		public Card attacker() {
			return attacker;
		}

		public Card defender() {
			return defender;
		}

		public int round() {
			return round;
		}

		public int attackerPv() {
			return attackerPv;
		}

		public int defenderPv() {
			return defenderPv;
		}

		public List<Contribution> contributions() {
			return List.copyOf(contributions);
		}

		/** Somma dei contributi, mai sotto 0: è il danno che riceve la DEF del difensore. */
		public int total() {
			int total = 0;
			for (Contribution contribution : contributions) {
				total += contribution.amount();
			}
			return Math.max(0, total);
		}

		public void add(int amount, String source) {
			contributions.add(new Contribution(amount, source));
		}
	}

	/** Il danno che una carta riceve dall'attacco avversario, prima che tocchi la sua DEF. */
	final class DamageTakenContext {
		private final PlayerSide side;
		private final Card card;
		private final int requestedDamage;
		private int damage;
		private final List<Contribution> reductions = new ArrayList<>();

		public DamageTakenContext(PlayerSide side, Card card, int requestedDamage) {
			this.side = side;
			this.card = card;
			this.requestedDamage = requestedDamage;
			this.damage = requestedDamage;
		}

		public PlayerSide side() {
			return side;
		}

		public Card card() {
			return card;
		}

		public int requestedDamage() {
			return requestedDamage;
		}

		/** Il danno dopo le riduzioni, mai sotto 0. */
		public int damage() {
			return Math.max(0, damage);
		}

		public List<Contribution> reductions() {
			return List.copyOf(reductions);
		}

		/**
		 * Riduce il danno di {@code amount}, ma non sotto 0: un valore negativo non lo aumenta. Nel log
		 * la riduzione compare con il segno meno, per quanto ha tolto davvero.
		 */
		public void reduceDamage(int amount, String source) {
			int reduction = Math.min(Math.max(0, amount), Math.max(0, damage));
			damage -= reduction;
			reductions.add(new Contribution(-reduction, source));
		}
	}

	/**
	 * Il danno ai PV del giocatore la cui carta è stata sconfitta: l'ATK in eccesso sulla DEF che la
	 * carta aveva prima dell'attacco. Non c'è se le due carte si sconfiggono a vicenda.
	 */
	final class PvDamageContext {
		private final PlayerSide side;
		private final Card defeatedCard;
		private final int excessDamage;
		private int damage;
		private final List<Contribution> reductions = new ArrayList<>();

		public PvDamageContext(PlayerSide side, Card defeatedCard, int excessDamage) {
			this.side = side;
			this.defeatedCard = defeatedCard;
			this.excessDamage = Math.max(0, excessDamage);
			this.damage = this.excessDamage;
		}

		public PlayerSide side() {
			return side;
		}

		public Card defeatedCard() {
			return defeatedCard;
		}

		public int excessDamage() {
			return excessDamage;
		}

		/** Il danno dopo le riduzioni, mai sotto 0. La partita non toglie più dei PV rimasti. */
		public int damage() {
			return Math.max(0, damage);
		}

		public List<Contribution> reductions() {
			return List.copyOf(reductions);
		}

		/** Come {@link DamageTakenContext#reduceDamage}: mai sotto 0, registrata con il segno meno. */
		public void reduceDamage(int amount, String source) {
			int reduction = Math.min(Math.max(0, amount), Math.max(0, damage));
			damage -= reduction;
			reductions.add(new Contribution(-reduction, source));
		}
	}

	/** @param mutualDeath vero se anche l'altra carta è stata sconfitta nello stesso round */
	record CardDefeatedContext(PlayerSide side, Card card, boolean mutualDeath, int round) {
	}

	/**
	 * Una voce di ATK, DEF o danno nel log.
	 *
	 * @param amount quanto aggiunge; negativo per le riduzioni di danno
	 * @param source da dove arriva, in testo libero per il log
	 */
	record Contribution(int amount, String source) {
	}
}