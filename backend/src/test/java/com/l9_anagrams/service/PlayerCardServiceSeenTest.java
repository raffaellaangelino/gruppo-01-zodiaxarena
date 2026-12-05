package com.l9_anagrams.service;

import static com.l9_anagrams.service.PackTestData.SIGN;
import static com.l9_anagrams.service.PackTestData.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.dto.CollectionCardDto;
import com.l9_anagrams.dto.CollectionSeenRequestDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;
import com.l9_anagrams.service.impl.PlayerCardServiceImpl;

/**
 * Carte nuove (isNew, POST /api/collection/seen, §4.2) e copie possedute per il dettaglio (§4.3).
 *
 * Collezione di prova:
 * - Comune 1: copie 10 (nel Cielo) e 11 (appena ricevuta, nuova)
 * - Leggendaria 2: copia 20, già vista
 */
class PlayerCardServiceSeenTest {

	private static final long APP_USER_ID = 5L;
	private static final long PLAYER_ID = 1L;

	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final TradeRepo tradeRepo = mock(TradeRepo.class);

	private final PlayerCardService service = new PlayerCardServiceImpl(playerCardRepo, playerRepo,
			cardDefinitionRepo, deckRepo, tradeRepo, new TradableCopiesCalculator(playerCardRepo, deckRepo),
			mock(TradeService.class));

	private final Player player = new Player();
	private final CardDefinition common = creature(1L, PlanetTier.COMMON);
	private final CardDefinition legendary = creature(2L, PlanetTier.LEGENDARY);
	private final List<PlayerCard> copies = new ArrayList<>();

	@BeforeEach
	void setUp() {
		player.setId(PLAYER_ID);
		PlayerCard inDeck = copy(10L, common, false);
		copy(11L, common, true);
		copy(20L, legendary, false);

		Deck deck = new Deck();
		deck.setPlayer(player);
		deck.getPlayerCards().add(inDeck);

		when(playerRepo.findByAppUserId(APP_USER_ID)).thenReturn(Optional.of(player));
		when(playerCardRepo.findByPlayerId(PLAYER_ID)).thenReturn(copies);
		when(deckRepo.findByPlayerId(PLAYER_ID)).thenReturn(List.of(deck));
		when(playerCardRepo.findOwnedCardDefinitionIdsByType(anyLong(), any())).thenReturn(List.of());
		when(cardDefinitionRepo.findByType(any())).thenReturn(List.of());
	}

	// --- isNew e seen ---------------------------------------------------------------

	@Test
	void aCardIsNewWhileOneOfItsCopiesIsUnseen() {
		Map<Long, CollectionCardDto> cards = service.getCollection(APP_USER_ID).cards().stream()
				.collect(Collectors.toMap(CollectionCardDto::cardId, card -> card));

		assertTrue(cards.get(1L).isNew());
		assertFalse(cards.get(2L).isNew());
	}

	@Test
	void seenMarksOnlyThePlayersCopiesOnceForRepeatedIds() {
		service.markSeen(APP_USER_ID, new CollectionSeenRequestDto(List.of(1L, 1L, 999L)));

		// La query filtra per giocatore: le carte degli altri non cambiano; 999 non è sua e non cambia nulla
		verify(playerCardRepo).markSeen(PLAYER_ID, Set.of(1L, 999L));
	}

	@Test
	void seenWithAnEmptyListDoesNothing() {
		service.markSeen(APP_USER_ID, new CollectionSeenRequestDto(List.of()));

		verify(playerCardRepo, never()).markSeen(anyLong(), any());
	}

	@Test
	void seenWithoutAPlayerProfileIsNotFound() {
		assertThrows(ResourceNotFoundException.class,
				() -> service.markSeen(99L, new CollectionSeenRequestDto(List.of(1L))));
	}

	// --- copie per il dettaglio della carta --------------------------------------------

	@Test
	void ownershipFollowsTheRecycleRules() {
		// Comune: 2 copie, una nel Cielo → 1 riciclabile
		assertEquals(new CardDetailDto.Owned(2, true, 1, 5), service.ownership(PLAYER_ID, common));
		// Leggendaria: l'ultima copia non si ricicla
		assertEquals(new CardDetailDto.Owned(1, false, 0, 60), service.ownership(PLAYER_ID, legendary));
	}

	@Test
	void ownershipOfACardNotOwnedIsZero() {
		CardDefinition rare = creature(3L, PlanetTier.RARE);

		assertEquals(new CardDetailDto.Owned(0, false, 0, 10), service.ownership(PLAYER_ID, rare));
	}

	private static CardDefinition creature(long id, PlanetTier tier) {
		return withId(new CardDefinition(SIGN, new Planet(tier.name(), tier, 1, 1), "card.png"), id);
	}

	private PlayerCard copy(long id, CardDefinition card, boolean unseen) {
		PlayerCard copy = new PlayerCard(player, card);
		copy.setId(id);
		copy.setUnseen(unseen);
		copies.add(copy);
		return copy;
	}
}
