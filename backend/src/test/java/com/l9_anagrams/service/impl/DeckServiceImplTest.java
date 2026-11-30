package com.l9_anagrams.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.DeckValidationDto;
import com.l9_anagrams.dto.deck.DeckListResponse;
import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.dto.deck.DeckResponse.DeckProblem;
import com.l9_anagrams.dto.deck.DeckSaveRequest;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult.DeckRuleProblem;
import com.l9_anagrams.integration.engine.exception.EngineClientException;
import com.l9_anagrams.integration.engine.mapper.DeckSnapshotMapper;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;

class DeckServiceImplTest {
	private static final String EMAIL = "player@test";
	private static final long DECK_ID = 7L;

	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final EngineClient engineClient = mock(EngineClient.class);

	private final DeckServiceImpl service = new DeckServiceImpl(
			deckRepo, playerRepo, playerCardRepo, engineClient, new DeckSnapshotMapper());

	private final Player player = new Player();
	private final List<PlayerCard> owned = new ArrayList<>();
	private final Deck deck = new Deck();

	// Carte del catalogo: id 1 = creatura Sole, id 2 = creatura Luna, id 101 = Ascendente
	private final CardDefinition sole = creature(1L, "Ariete", SignType.FIRE, "Sole");
	private final CardDefinition luna = creature(2L, "Cancro", SignType.WATER, "Luna");
	private final CardDefinition ascendant = ascendant(101L, "Leone", SignType.FIRE);

	@BeforeEach
	void setUp() {
		player.setId(1L);
		when(playerRepo.findByAppUserEmail(EMAIL)).thenReturn(Optional.of(player));
		when(playerCardRepo.findByPlayerId(1L)).thenReturn(owned);
		when(deckRepo.saveAndFlush(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

		deck.setId(DECK_ID);
		deck.setPlayer(player);
		deck.setName("Cielo");
		deck.setUpdatedAt(Instant.parse("2026-11-30T10:00:00Z"));
		when(deckRepo.findByIdAndPlayerId(DECK_ID, 1L)).thenReturn(Optional.of(deck));

		own(10L, sole);
		own(11L, luna);
		own(12L, ascendant);
	}

	@Test
	void deckResponseUsesEngineValidation() {
		when(engineClient.validateDeck(any())).thenReturn(result(false,
				new DeckRuleProblem("V2", "ASCENDANT_MISSING", null, null),
				new DeckRuleProblem("V4", "PLANET_MISSING", null, "MARTE"),
				new DeckRuleProblem("V8", "ELEMENT_MISSING", SignType.AIR, null)));

		DeckResponse response = service.getDeck(EMAIL, DECK_ID);

		assertFalse(response.valid());
		assertEquals(List.of(
				new DeckProblem("V2", "ASCENDANT_MISSING", null, null),
				new DeckProblem("V4", "PLANET_MISSING", null, DeckSlot.MARTE),
				new DeckProblem("V8", "ELEMENT_MISSING", SignType.AIR, null)),
				response.problems());
		assertEquals(balance(1, 2, 3, 0), response.elementBalance());
	}

	@Test
	void validDeckHasNoProblems() {
		when(engineClient.validateDeck(any())).thenReturn(result(true));

		DeckResponse response = service.getDeck(EMAIL, DECK_ID);

		assertTrue(response.valid());
		assertTrue(response.problems().isEmpty());
	}

	@Test
	void savedDeckIsSentToEngineWithAscendantAndCreatures() {
		when(engineClient.validateDeck(any())).thenReturn(result(true));

		service.updateDeck(EMAIL, DECK_ID, request(DeckSlot.SOLE, 1L, DeckSlot.LUNA, 2L, DeckSlot.ASCENDANT, 101L));

		ArgumentCaptor<DeckSnapshot> sent = ArgumentCaptor.forClass(DeckSnapshot.class);
		verify(engineClient).validateDeck(sent.capture());
		assertEquals("Leone", sent.getValue().ascendant().orElseThrow().sign().name());
		assertEquals(List.of("Sole", "Luna"),
				sent.getValue().cards().stream().map(card -> card.planet().name()).toList());
	}

	@Test
	void listAsksEngineForEveryDeck() {
		Deck other = new Deck();
		other.setId(8L);
		other.setName("Altro");
		other.setUpdatedAt(Instant.parse("2026-11-29T10:00:00Z"));
		when(deckRepo.findByPlayerId(1L)).thenReturn(List.of(deck, other));
		when(engineClient.validateDeck(any())).thenReturn(
				result(true),
				result(false, new DeckRuleProblem("V2", "ASCENDANT_MISSING", null, null),
						new DeckRuleProblem("V3", "CARD_COUNT", null, null)));

		DeckListResponse response = service.listDecks(EMAIL);

		verify(engineClient, times(2)).validateDeck(any());
		assertTrue(response.items().get(0).valid());
		assertEquals(0, response.items().get(0).problemCount());
		assertFalse(response.items().get(1).valid());
		assertEquals(2, response.items().get(1).problemCount());
	}

	@Test
	void creatureInAnotherPlanetSlotIsSavedAsDraft() {
		when(engineClient.validateDeck(any())).thenReturn(result(false,
				new DeckRuleProblem("V4", "PLANET_MISSING", null, "SOLE"),
				new DeckRuleProblem("V4", "PLANET_DUPLICATE", null, "LUNA")));

		DeckResponse response = service.updateDeck(EMAIL, DECK_ID, request(DeckSlot.MARTE, 1L));

		assertEquals(1, deck.getPlayerCards().size());
		assertFalse(response.valid());
		verify(deckRepo).saveAndFlush(deck);
	}

	@Test
	void ascendantInPlanetSlotIsInvalidSlot() {
		RuleViolationException error = assertThrows(RuleViolationException.class,
				() -> service.updateDeck(EMAIL, DECK_ID, request(DeckSlot.SOLE, 101L)));

		assertEquals(ApiErrorCode.INVALID_SLOT, error.getCode());
		verify(deckRepo, never()).saveAndFlush(any());
		verify(engineClient, never()).validateDeck(any());
	}

	@Test
	void creatureInAscendantSlotIsInvalidSlot() {
		RuleViolationException error = assertThrows(RuleViolationException.class,
				() -> service.updateDeck(EMAIL, DECK_ID, request(DeckSlot.ASCENDANT, 1L)));

		assertEquals(ApiErrorCode.INVALID_SLOT, error.getCode());
		verify(deckRepo, never()).saveAndFlush(any());
	}

	@Test
	void cardNotOwnedComesBeforeInvalidSlot() {
		RuleViolationException error = assertThrows(RuleViolationException.class,
				() -> service.updateDeck(EMAIL, DECK_ID, request(DeckSlot.SOLE, 101L, DeckSlot.LUNA, 999L)));

		assertEquals(ApiErrorCode.CARD_NOT_OWNED, error.getCode());
	}

	@Test
	void engineUnavailableIsServiceUnavailable() {
		when(engineClient.validateDeck(any())).thenThrow(
				new EngineClientException(HttpStatus.SERVICE_UNAVAILABLE, null, "Engine is unavailable"));

		ApiException error = assertThrows(ApiException.class,
				() -> service.updateDeck(EMAIL, DECK_ID, request(DeckSlot.SOLE, 1L)));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatus());
		assertEquals(ApiErrorCode.ENGINE_UNAVAILABLE, error.getCode());
	}

	@Test
	void engineTimeoutIsServiceUnavailable() {
		when(engineClient.validateDeck(any())).thenThrow(
				new EngineClientException(HttpStatus.GATEWAY_TIMEOUT, null, "Engine request timed out"));

		ApiException error = assertThrows(ApiException.class, () -> service.getDeck(EMAIL, DECK_ID));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatus());
	}

	@Test
	void unknownPlanetFromEngineIsInvalidEngineResponse() {
		when(engineClient.validateDeck(any())).thenReturn(result(false,
				new DeckRuleProblem("V4", "PLANET_MISSING", null, "PLUTONE")));

		ApiException error = assertThrows(ApiException.class, () -> service.getDeck(EMAIL, DECK_ID));

		assertEquals(HttpStatus.BAD_GATEWAY, error.getStatus());
		assertEquals(ApiErrorCode.INVALID_ENGINE_RESPONSE, error.getCode());
	}

	@Test
	void validateDeckForChallengesListsViolations() {
		when(engineClient.validateDeck(any())).thenReturn(result(false,
				new DeckRuleProblem("V4", "PLANET_MISSING", null, "SOLE"),
				new DeckRuleProblem("V8", "ELEMENT_MISSING", SignType.EARTH, null)));

		DeckValidationDto validation = service.validateDeck(player, deck);

		assertFalse(validation.valid());
		assertEquals(List.of("V4: PLANET_MISSING SOLE", "V8: ELEMENT_MISSING EARTH"), validation.violations());
	}

	// ------------------------------------------------------------------ dati di prova

	private void own(Long copyId, CardDefinition definition) {
		PlayerCard card = new PlayerCard();
		card.setId(copyId);
		card.setPlayer(player);
		card.setCardDefinition(definition);
		owned.add(card);
	}

	private static DeckSaveRequest request(Object... slotsAndIds) {
		Map<DeckSlot, Long> slots = new HashMap<>();
		for (int index = 0; index < slotsAndIds.length; index += 2) {
			slots.put((DeckSlot) slotsAndIds[index], (Long) slotsAndIds[index + 1]);
		}
		return new DeckSaveRequest("Cielo", slots);
	}

	private static DeckValidationResult result(boolean valid, DeckRuleProblem... problems) {
		return new DeckValidationResult(valid, List.of(problems), balance(1, 2, 3, 0));
	}

	private static Map<SignType, Integer> balance(int fire, int water, int earth, int air) {
		Map<SignType, Integer> balance = new EnumMap<>(SignType.class);
		balance.put(SignType.FIRE, fire);
		balance.put(SignType.WATER, water);
		balance.put(SignType.EARTH, earth);
		balance.put(SignType.AIR, air);
		return balance;
	}

	private static CardDefinition creature(Long id, String sign, SignType type, String planet) {
		CardDefinition card = new CardDefinition(new Sign(sign, type, 7, 13),
				new Planet(planet, PlanetTier.COMMON, 8, 9), "img");
		card.setId(id);
		return card;
	}

	private static CardDefinition ascendant(Long id, String sign, SignType type) {
		CardDefinition card = new CardDefinition(new Sign(sign, type, 7, 13), "asc");
		card.setId(id);
		return card;
	}
}
