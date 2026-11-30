package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.DeckValidationDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.repo.DeckRepo;

class ChallengeDeckServiceTest {
	private static final long DECK_ID = 5L;

	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final DeckService deckService = mock(DeckService.class);
	private final ChallengeDeckService service = new ChallengeDeckService(deckRepo, deckService);

	private final Player player = new Player();
	private final Deck deck = new Deck();
	private final CardDefinition ascendant = new CardDefinition(new Sign("Leone", SignType.FIRE, 7, 13), "asc");

	@BeforeEach
	void setUp() {
		player.setId(1L);
		player.setGod(God.ERA);
		deck.setAscendant(copy(20L, ascendant));
		deck.getPlayerCards().add(copy(11L, creature("Cancro", "Luna")));
		deck.getPlayerCards().add(copy(10L, creature("Ariete", "Sole")));
		when(deckRepo.findByIdAndPlayerId(DECK_ID, 1L)).thenReturn(Optional.of(deck));
	}

	@Test
	void validDeckBecomesSnapshotWithGodAscendantAndOrderedCards() {
		when(deckService.validateDeck(player, deck)).thenReturn(new DeckValidationDto(true, List.of()));

		ChallengeDeckSnapshot snapshot = service.snapshotOwnedDeck(player, DECK_ID);

		assertEquals(God.ERA, snapshot.getGod());
		assertEquals(ascendant, snapshot.getAscendantCardDefinition());
		assertEquals(List.of("Ariete", "Cancro"), snapshot.getCardSnapshots().stream()
				.map(card -> card.getCardDefinition().getSign().getName())
				.toList());
	}

	@Test
	void invalidDeckIsDeckInvalidWithViolations() {
		List<String> violations = List.of("V2: ASCENDANT_MISSING", "V4: PLANET_MISSING MARTE");
		when(deckService.validateDeck(player, deck)).thenReturn(new DeckValidationDto(false, violations));

		RuleViolationException error = assertThrows(RuleViolationException.class,
				() -> service.snapshotOwnedDeck(player, DECK_ID));

		assertEquals(ApiErrorCode.DECK_INVALID, error.getCode());
		assertEquals(violations, error.getViolations());
	}

	@Test
	void playerWithoutGodIsRejectedBeforeAskingTheEngine() {
		player.setGod(null);

		RuleViolationException error = assertThrows(RuleViolationException.class,
				() -> service.snapshotOwnedDeck(player, DECK_ID));

		assertEquals(ApiErrorCode.DECK_INVALID, error.getCode());
		assertEquals(List.of("FACTION_MISSING"), error.getViolations());
		verify(deckService, never()).validateDeck(any(), any());
	}

	@Test
	void engineUnavailableStopsTheChallenge() {
		when(deckService.validateDeck(player, deck)).thenThrow(new ApiException(
				HttpStatus.SERVICE_UNAVAILABLE, ApiErrorCode.ENGINE_UNAVAILABLE, "Engine is unavailable"));

		ApiException error = assertThrows(ApiException.class, () -> service.snapshotOwnedDeck(player, DECK_ID));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatus());
		assertEquals(ApiErrorCode.ENGINE_UNAVAILABLE, error.getCode());
	}

	@Test
	void deckOfAnotherPlayerIsNotFound() {
		assertThrows(ResourceNotFoundException.class, () -> service.snapshotOwnedDeck(player, 99L));
	}

	private static PlayerCard copy(Long id, CardDefinition definition) {
		PlayerCard card = new PlayerCard();
		card.setId(id);
		card.setCardDefinition(definition);
		return card;
	}

	private static CardDefinition creature(String sign, String planet) {
		return new CardDefinition(new Sign(sign, SignType.FIRE, 7, 13),
				new Planet(planet, PlanetTier.COMMON, 8, 9), "img");
	}
}
