package com.l9_anagrams.service;

import static com.l9_anagrams.service.PackTestData.SIGN;
import static com.l9_anagrams.service.PackTestData.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.dto.trade.TradeEventDto;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Trade;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.enums.TradeInvalidReason;
import com.l9_anagrams.enums.TradeSide;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.FriendshipRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;

import jakarta.persistence.EntityManager;

/**
 * Invalidazione degli scambi aperti dopo un riciclo (Contratto API §4.4, D-023).
 *
 * Dopo il riciclo il giocatore ha: carta A (riciclata) 1 copia, carta B (non riciclata) 3 copie,
 * tutte fuori dai mazzi. Gli scambi PENDING coprono i casi: parte del giocatore come proposer
 * (OFFERED) o come recipient (REQUESTED), ancora coperta o no, carta riciclata o no.
 */
class TradeServiceRecycleTest {

	private static final long ME = 1L;
	private static final long FRIEND = 2L;
	private static final long OTHER = 3L;
	private static final String STATUS_CHANGED = "TRADE_STATUS_CHANGED";

	private final TradeRepo tradeRepo = mock(TradeRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final NotificationService notificationService = mock(NotificationService.class);

	private final TradeService tradeService = new TradeService(tradeRepo, mock(PlayerRepo.class),
			mock(CardDefinitionRepo.class), mock(FriendshipRepo.class), new TradableCopiesCalculator(playerCardRepo, deckRepo),
			sseRegistry, notificationService, mock(EntityManager.class), mock(ExpirationService.class),
			mock(NatalDeckService.class));

	private final Player me = player(ME);
	private final Player friend = player(FRIEND);
	private final Player other = player(OTHER);
	private final CardDefinition cardA = card(1L);
	private final CardDefinition cardB = card(2L);

	@BeforeEach
	void setUp() {
		List<PlayerCard> remaining = new ArrayList<>();
		remaining.add(copy(100, cardA));
		remaining.add(copy(200, cardB));
		remaining.add(copy(201, cardB));
		remaining.add(copy(202, cardB));
		when(playerCardRepo.findByPlayerId(ME)).thenReturn(remaining);
		when(deckRepo.findByPlayerId(ME)).thenReturn(List.of());
	}

	@Test
	void invalidatesOnlyTradesWhoseSideIsNoLongerCovered() {
		Trade offeredTooMany = trade(10, me, friend, TradeSide.OFFERED, cardA, 2);    // 1 < 2 → INVALID
		Trade requestedStillOk = trade(11, friend, me, TradeSide.REQUESTED, cardA, 1); // 1 ≥ 1 → resta
		Trade requestedTooMany = trade(12, other, me, TradeSide.REQUESTED, cardA, 2);  // 1 < 2 → INVALID
		Trade notRecycledCard = trade(13, me, friend, TradeSide.OFFERED, cardB, 5);    // B non riciclata → resta
		Trade otherSideOnly = trade(14, me, friend, TradeSide.REQUESTED, cardA, 3);    // A è la parte dell'amico → resta
		otherSideOnly.addItem(TradeSide.OFFERED, cardB, 1);
		when(tradeRepo.findPendingInvolving(ME)).thenReturn(
				List.of(offeredTooMany, requestedStillOk, requestedTooMany, notRecycledCard, otherSideOnly));

		List<Long> invalidated = tradeService.invalidateAfterRecycle(me, Set.of(cardA.getId()));

		assertEquals(List.of(10L, 12L), invalidated);
		assertInvalid(offeredTooMany);
		assertInvalid(requestedTooMany);
		assertPending(requestedStillOk);
		assertPending(notRecycledCard);
		assertPending(otherSideOnly);
		verify(tradeRepo, times(2)).save(any());
	}

	@Test
	void notifiesTheOtherPlayerOfEachInvalidatedTrade() {
		Trade asProposer = trade(10, me, friend, TradeSide.OFFERED, cardA, 2);
		Trade asRecipient = trade(12, other, me, TradeSide.REQUESTED, cardA, 2);
		when(tradeRepo.findPendingInvolving(ME)).thenReturn(List.of(asProposer, asRecipient));

		tradeService.invalidateAfterRecycle(me, Set.of(cardA.getId()));

		verify(sseRegistry).sendAfterCommit(FRIEND, STATUS_CHANGED, new TradeEventDto(10L, "INVALID"));
		verify(sseRegistry).sendAfterCommit(OTHER, STATUS_CHANGED, new TradeEventDto(12L, "INVALID"));
		verify(sseRegistry, never()).sendAfterCommit(org.mockito.ArgumentMatchers.eq(ME), anyString(), any());
		verify(notificationService).notify(friend, NotificationType.TRADE_INVALID, me, NotificationRefDto.trade(10L));
		verify(notificationService).notify(other, NotificationType.TRADE_INVALID, me, NotificationRefDto.trade(12L));
	}

	@Test
	void nothingRecycledTouchesNoTrade() {
		assertTrue(tradeService.invalidateAfterRecycle(me, Set.of()).isEmpty());
		verify(tradeRepo, never()).findPendingInvolving(anyLong());
		verify(sseRegistry, never()).sendAfterCommit(anyLong(), anyString(), any());
	}

	@Test
	void noPendingTradesSkipsInventory() {
		when(tradeRepo.findPendingInvolving(ME)).thenReturn(List.of());

		assertTrue(tradeService.invalidateAfterRecycle(me, Set.of(cardA.getId())).isEmpty());
		verify(playerCardRepo, never()).findByPlayerId(anyLong());
	}

	// --- supporto -------------------------------------------------------------------

	private static void assertInvalid(Trade trade) {
		assertEquals(TradeStatus.INVALID, trade.getStatus());
		assertEquals(TradeInvalidReason.CARD_NO_LONGER_AVAILABLE, trade.getInvalidReason());
		assertNotNull(trade.getRespondedAt());
	}

	private static void assertPending(Trade trade) {
		assertEquals(TradeStatus.PENDING, trade.getStatus());
		assertNull(trade.getInvalidReason());
		assertNull(trade.getRespondedAt());
	}

	private static Trade trade(long id, Player proposer, Player recipient, TradeSide side, CardDefinition card, int qty) {
		Trade trade = new Trade();
		trade.setId(id);
		trade.setProposer(proposer);
		trade.setRecipient(recipient);
		trade.setStatus(TradeStatus.PENDING);
		trade.addItem(side, card, qty);
		return trade;
	}

	private static Player player(long id) {
		Player player = new Player();
		player.setId(id);
		return player;
	}

	private static CardDefinition card(long id) {
		return withId(new CardDefinition(SIGN, new Planet("Marte", PlanetTier.COMMON, 1, 1), "card.png"), id);
	}

	private PlayerCard copy(long id, CardDefinition card) {
		PlayerCard copy = new PlayerCard(me, card);
		copy.setId(id);
		return copy;
	}
}
