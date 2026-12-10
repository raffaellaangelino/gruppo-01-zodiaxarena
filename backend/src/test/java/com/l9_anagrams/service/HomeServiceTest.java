package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.ChallengeItemDto;
import com.l9_anagrams.dto.ChallengeListResponseDto;
import com.l9_anagrams.dto.PlayerReferenceDto;
import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.dto.home.CardThumbDto;
import com.l9_anagrams.dto.home.FullMoonDto;
import com.l9_anagrams.dto.home.HomeResponseDto;
import com.l9_anagrams.dto.home.ProgressDto;
import com.l9_anagrams.dto.home.WaitingItemDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto.PackDto;
import com.l9_anagrams.dto.shop.SunCounterDto;
import com.l9_anagrams.dto.trade.TradeCardDto;
import com.l9_anagrams.dto.trade.TradeItemDto;
import com.l9_anagrams.dto.trade.TradeListResponseDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.DeckRepo;

class HomeServiceTest {

	private static final String EMAIL = "p@test.it";
	private static final long PLAYER_ID = 1L;

	private final ChallengeService challengeService = mock(ChallengeService.class);
	private final TradeService tradeService = mock(TradeService.class);
	private final DeckService deckService = mock(DeckService.class);
	private final ShopService shopService = mock(ShopService.class);
	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final MissionService missionService = mock(MissionService.class);

	private final HomeService home = new HomeService(challengeService, tradeService, deckService, shopService,
			deckRepo, cardDefinitionRepo, missionService,
			new LunarCalendar(Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC)));

	private final PlayerReferenceDto alice = new PlayerReferenceDto(2L, "alice");
	private final PlayerReferenceDto bob = new PlayerReferenceDto(3L, "bob");

	@BeforeEach
	void setUp() {
		when(challengeService.list(EMAIL, "TO_PLAY")).thenReturn(new ChallengeListResponseDto(List.of()));
		when(tradeService.list(EMAIL, "RECEIVED")).thenReturn(new TradeListResponseDto(List.of()));
		when(deckRepo.findByPlayerId(PLAYER_ID)).thenReturn(List.of());
		when(shopService.listPacks(PLAYER_ID)).thenReturn(shop(0, List.of()));
		when(missionService.rewardedChallengesToday(PLAYER_ID)).thenReturn(new ProgressDto(0, 5));
		when(missionService.dailyMissionsToday(PLAYER_ID)).thenReturn(new ProgressDto(0, 4));
	}

	@Test
	void newPlayerHasEmptyHome() {
		HomeResponseDto dto = home.getHome(EMAIL, PLAYER_ID, true);

		assertTrue(dto.waiting().isEmpty());
		assertNull(dto.deck());
		assertNull(dto.packs());
		assertEquals(new ProgressDto(0, 5), dto.rewardedChallenges());
		assertEquals(new ProgressDto(0, 4), dto.missions());
		// ciclo 2026-11-24T14:53:33Z → 2026-12-24T01:28:15Z: finestra della Fazione chiusa
		assertEquals(new FullMoonDto(Instant.parse("2026-12-24T01:28:15Z"), false), dto.fullMoon());
	}

	@Test
	void summaryWithoutDeckSkipsDeckLookupAndValidation() {
		HomeResponseDto dto = home.getHome(EMAIL, PLAYER_ID, false);

		assertNull(dto.deck());
		assertEquals(new ProgressDto(0, 5), dto.rewardedChallenges());
		verifyNoInteractions(deckRepo, deckService, cardDefinitionRepo);
	}

	@Test
	void waitingListsChallengesThenReplaysThenPendingTrades() {
		LocalDateTime now = LocalDateTime.now();
		when(challengeService.list(EMAIL, "TO_PLAY")).thenReturn(new ChallengeListResponseDto(List.of(
				challenge(88L, ChallengeStatus.PLAYED, alice, now, 500L),
				challenge(31L, ChallengeStatus.PENDING, bob, now, null))));
		when(tradeService.list(EMAIL, "RECEIVED")).thenReturn(new TradeListResponseDto(List.of(
				trade(12L, TradeStatus.PENDING, alice,
						List.of(new TradeCardDto(1L, 1)),
						List.of(new TradeCardDto(2L, 1), new TradeCardDto(3L, 1))),
				trade(13L, TradeStatus.DECLINED, bob, List.of(), List.of()))));

		List<WaitingItemDto> waiting = home.getHome(EMAIL, PLAYER_ID, true).waiting();

		assertEquals(3, waiting.size());
		assertEquals(WaitingItemDto.CHALLENGE_RECEIVED, waiting.get(0).kind());
		assertEquals(31L, waiting.get(0).id());
		assertEquals(bob, waiting.get(0).from());
		assertEquals(now, waiting.get(0).receivedAt());

		assertEquals(WaitingItemDto.REPLAY_UNSEEN, waiting.get(1).kind());
		assertEquals(500L, waiting.get(1).id()); // id della partita, non della sfida
		assertEquals(alice, waiting.get(1).opponent());

		assertEquals(WaitingItemDto.TRADE_RECEIVED, waiting.get(2).kind());
		assertEquals(12L, waiting.get(2).id());
		assertEquals(2, waiting.get(2).cardsOffered()); // receive
		assertEquals(1, waiting.get(2).cardsRequested()); // give
	}

	@Test
	void affordableIsBalanceOverCheapestPack() {
		when(shopService.listPacks(PLAYER_ID)).thenReturn(shop(340, List.of(pack(300), pack(100))));

		HomeResponseDto dto = home.getHome(EMAIL, PLAYER_ID, true);

		assertEquals(3, dto.packs().affordable());
		assertEquals(new SunCounterDto(6, 10), dto.packs().sunCounter());
	}

	@Test
	void deckIsTheMostRecentlyUpdatedWithCardsInSlotOrder() {
		Deck old = deck(10L, Instant.parse("2026-01-01T00:00:00Z"));
		Deck recent = deck(11L, Instant.parse("2026-06-01T00:00:00Z"));
		when(deckRepo.findByPlayerId(PLAYER_ID)).thenReturn(List.of(old, recent));

		Map<DeckSlot, Long> slots = new EnumMap<>(DeckSlot.class);
		slots.put(DeckSlot.ASCENDANT, 99L);
		slots.put(DeckSlot.LUNA, 7L);
		slots.put(DeckSlot.SOLE, 5L);
		when(deckService.getDeck(EMAIL, 11L)).thenReturn(
				new DeckResponse(11L, "Cielo di Fuoco", recent.getUpdatedAt(), slots, true, List.of(), Map.of(), Map.of()));
		when(cardDefinitionRepo.findAllById(any())).thenReturn(List.of(card(7L, "LUNA-CANCRO-I", "za-007-luna-cancro.png"),
				card(5L, "SOLE-LEONE-I", "za-005-sole-leone.png")));

		HomeResponseDto dto = home.getHome(EMAIL, PLAYER_ID, true);

		assertEquals("Cielo di Fuoco", dto.deck().name());
		assertTrue(dto.deck().valid());
		assertEquals(List.of(
				new CardThumbDto(5L, "SOLE-LEONE-I", "za-005-sole-leone.png"),
				new CardThumbDto(7L, "LUNA-CANCRO-I", "za-007-luna-cancro.png")),
				dto.deck().cards());
	}

	@Test
	void engineDownHidesDeckButHomeLoads() {
		when(deckRepo.findByPlayerId(PLAYER_ID)).thenReturn(List.of(deck(10L, Instant.now())));
		when(deckService.getDeck(EMAIL, 10L)).thenThrow(
				new ApiException(HttpStatus.SERVICE_UNAVAILABLE, ApiErrorCode.ENGINE_UNAVAILABLE, "down"));

		HomeResponseDto dto = home.getHome(EMAIL, PLAYER_ID, true);

		assertNull(dto.deck());
		assertFalse(dto.waiting() == null);
	}

	// ------------------------------------------------------------------ dati

	private static ChallengeItemDto challenge(Long id, ChallengeStatus status, PlayerReferenceDto opponent,
			LocalDateTime createdAt, Long matchId) {
		return new ChallengeItemDto(id, status, "RECEIVED", opponent, createdAt, null, false, matchId, null);
	}

	private static TradeItemDto trade(Long id, TradeStatus status, PlayerReferenceDto counterpart,
			List<TradeCardDto> give, List<TradeCardDto> receive) {
		return new TradeItemDto(id, status, "RECEIVED", counterpart, give, receive, LocalDateTime.now(), null, null);
	}

	private static ShopPacksResponseDto shop(long balance, List<PackDto> packs) {
		return new ShopPacksResponseDto(balance, new SunCounterDto(6, 10), packs);
	}

	private static PackDto pack(int price) {
		return new PackDto("P" + price, "Pack", "role", price, 5, List.of(), Map.of(), List.of(), null, true, null, null);
	}

	private static Deck deck(Long id, Instant updatedAt) {
		Deck deck = new Deck();
		deck.setId(id);
		deck.setUpdatedAt(updatedAt);
		return deck;
	}

	private static CardDefinition card(Long id, String code, String imgId) {
		CardDefinition card = new CardDefinition();
		card.setId(id);
		card.setCode(code);
		card.setImgId(imgId);
		return card;
	}
}
