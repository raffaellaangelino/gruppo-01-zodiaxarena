package com.l9_anagrams.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.DeckValidationDto;
import com.l9_anagrams.entity.ChallengeDeckCardSnapshot;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.repo.DeckRepo;

/** Copia di un mazzo al momento della sfida, così le modifiche successive non cambiano la partita. */
@Service
public class ChallengeDeckService {
	private final DeckRepo deckRepo;
	private final DeckService deckService;

	public ChallengeDeckService(DeckRepo deckRepo, DeckService deckService) {
		this.deckRepo = deckRepo;
		this.deckService = deckService;
	}

	/**
	 * Copia un mazzo del giocatore dopo averlo fatto validare dall'engine.
	 *
	 * <p>
	 * La copia salva anche la Fazione (D-015) e l'Ascendente del momento. Le carte sono ordinate
	 * per id della copia, perché nel mazzo sono un {@code Set}.
	 *
	 * @return la copia non ancora salvata, da agganciare alla sfida
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il mazzo non esiste o è di un altro giocatore
	 * @throws RuleViolationException    422 DECK_INVALID se manca la Fazione o l'engine rifiuta il mazzo
	 * @throws ApiException              503 ENGINE_UNAVAILABLE se l'engine non risponde
	 */
	@Transactional(readOnly = true)
	public ChallengeDeckSnapshot snapshotOwnedDeck(Player player, Long deckId) {
		Deck deck = deckRepo.findByIdAndPlayerId(deckId, player.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Mazzo non trovato"));

		// La copia salva la Fazione del momento (D-015): senza Dio scelto non si gioca
		if (player.getGod() == null) {
			throw new RuleViolationException(ApiErrorCode.DECK_INVALID, List.of("FACTION_MISSING"));
		}

		// Esito ufficiale dell'engine: se non risponde, 503 ENGINE_UNAVAILABLE e la sfida non parte
		DeckValidationDto validation = deckService.validateDeck(player, deck);
		if (!validation.valid()) {
			throw new RuleViolationException(ApiErrorCode.DECK_INVALID, validation.violations());
		}

		ChallengeDeckSnapshot snapshot = new ChallengeDeckSnapshot();
		snapshot.setCapturedAt(LocalDateTime.now());
		snapshot.setGod(player.getGod());
		snapshot.setAscendantCardDefinition(
				deck.getAscendant() == null ? null : deck.getAscendant().getCardDefinition());

		// Deck.playerCards è un Set: ordine stabile per id della copia
		List<PlayerCard> deckCards = deck.getPlayerCards().stream()
				.sorted(Comparator.comparing(PlayerCard::getId))
				.toList();
		List<ChallengeDeckCardSnapshot> cards = new ArrayList<>();
		for (int position = 0; position < deckCards.size(); position++) {
			ChallengeDeckCardSnapshot card = new ChallengeDeckCardSnapshot();
			card.setDeckSnapshot(snapshot);
			card.setCardDefinition(deckCards.get(position).getCardDefinition());
			card.setPosition(position);
			cards.add(card);
		}
		snapshot.setCardSnapshots(cards);
		return snapshot;
	}
}
