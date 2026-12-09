package com.l9_anagrams.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.PlayerCardRepo;

/**
 * Regole delle copie scambiabili (contratto §4.2 {@code tradableCopies}, §9, D-023), in un solo punto
 * per scambi e collezione.
 *
 * <p>
 * Non sono scambiabili:
 * <ul>
 * <li>le copie dentro un mazzo qualsiasi, come carta o come Ascendente;</li>
 * <li>il Sole iniziale (pianeta Sole nel segno del giocatore): ne resta sempre almeno 1 copia.</li>
 * </ul>
 *
 * <p>
 * {@code tradableCopies = quantity - max(copieNeiMazzi, 1 se è il Sole iniziale altrimenti 0)}:
 * il Sole iniziale di solito è anche nel mazzo, ed è la stessa copia, che non si conta due volte.
 * Le copie offerte in scambi PENDING non sono bloccate: vince il primo scambio accettato.
 */
@Component
public class TradableCopiesCalculator {
	private static final String SUN_PLANET_NAME = "Sole";

	private final PlayerCardRepo playerCardRepo;
	private final DeckRepo deckRepo;

	public TradableCopiesCalculator(PlayerCardRepo playerCardRepo, DeckRepo deckRepo) {
		this.playerCardRepo = playerCardRepo;
		this.deckRepo = deckRepo;
	}

	/** Fotografia delle copie del giocatore in questo momento (va letta dentro una transazione). */
	public Inventory inventoryOf(Player player) {
		// Copie per carta del catalogo, dalla più recente (id più alto)
		Map<Long, List<PlayerCard>> copiesByCard = new LinkedHashMap<>();
		playerCardRepo.findByPlayerId(player.getId()).stream()
				.sorted(Comparator.comparing(PlayerCard::getId).reversed())
				.forEach(copy -> copiesByCard
						.computeIfAbsent(copy.getCardDefinition().getId(), id -> new java.util.ArrayList<>())
						.add(copy));

		// Copie usate da almeno uno dei mazzi del giocatore
		Set<Long> copiesInDecks = new HashSet<>();
		for (Deck deck : deckRepo.findByPlayerId(player.getId())) {
			if (deck.getAscendant() != null) {
				copiesInDecks.add(deck.getAscendant().getId());
			}
			deck.getPlayerCards().forEach(copy -> copiesInDecks.add(copy.getId()));
		}

		Long starterSunCardId = copiesByCard.values().stream()
				.map(copies -> copies.get(0).getCardDefinition())
				.filter(card -> isStarterSun(card, player))
				.map(CardDefinition::getId)
				.findFirst()
				.orElse(null);

		return new Inventory(copiesByCard, copiesInDecks, starterSunCardId);
	}

	private boolean isStarterSun(CardDefinition card, Player player) {
		return card.getPlanet() != null
				&& SUN_PLANET_NAME.equals(card.getPlanet().getName())
				&& player.getSunSign() != null
				&& card.getSign() != null
				&& player.getSunSign().getId().equals(card.getSign().getId());
	}

	/** Copie possedute da un giocatore, con le regole di scambiabilità già applicate. */
	public static final class Inventory {
		private final Map<Long, List<PlayerCard>> copiesByCard;
		private final Set<Long> copiesInDecks;
		private final Long starterSunCardId;

		private Inventory(Map<Long, List<PlayerCard>> copiesByCard, Set<Long> copiesInDecks, Long starterSunCardId) {
			this.copiesByCard = copiesByCard;
			this.copiesInDecks = copiesInDecks;
			this.starterSunCardId = starterSunCardId;
		}

		/** Carte del catalogo possedute (almeno una copia). */
		public Set<Long> ownedCardIds() {
			return copiesByCard.keySet();
		}

		public int quantity(Long cardId) {
			return copiesByCard.getOrDefault(cardId, List.of()).size();
		}

		public boolean inDeck(Long cardId) {
			return copiesByCard.getOrDefault(cardId, List.of()).stream()
					.anyMatch(copy -> copiesInDecks.contains(copy.getId()));
		}

		public int tradableCopies(Long cardId) {
			List<PlayerCard> copies = copiesByCard.getOrDefault(cardId, List.of());
			long inDecks = copies.stream().filter(copy -> copiesInDecks.contains(copy.getId())).count();
			int reserved = (int) Math.max(inDecks, cardId.equals(starterSunCardId) ? 1 : 0);
			return Math.max(0, copies.size() - reserved);
		}

		/**
		 * Le copie da cedere: solo copie fuori da ogni mazzo, dalla più recente.
		 *
		 * <p>
		 * Chi chiama deve aver già verificato {@code quantity <= tradableCopies}, così il Sole
		 * iniziale conserva sempre almeno una copia.
		 */
		public List<PlayerCard> pickCopiesToGive(Long cardId, int quantity) {
			return copiesByCard.getOrDefault(cardId, List.of()).stream()
					.filter(copy -> !copiesInDecks.contains(copy.getId()))
					.limit(quantity)
					.toList();
		}
	}
}
