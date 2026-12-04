package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.ChallengeEventDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.dto.trade.TradeEventDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.Trade;
import com.l9_anagrams.enums.ChallengeCancelReason;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.TradeRepo;

/**
 * Scadenza di sfide e scambi dopo 7 giorni (B3). L'orologio è fermo a NOW: le risorse sono create
 * in modo da scadere appena prima, esattamente a, o appena dopo NOW.
 */
class ExpirationServiceTest {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);
	private static final long CHALLENGER = 1L;
	private static final long CHALLENGED = 2L;

	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final TradeRepo tradeRepo = mock(TradeRepo.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final NotificationService notificationService = mock(NotificationService.class);

	private final ExpirationService service = new ExpirationService(challengeRepo, tradeRepo, sseRegistry,
			notificationService, Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

	private final Player challenger = player(CHALLENGER);
	private final Player challenged = player(CHALLENGED);

	// --- durata ---------------------------------------------------------------------

	@Test
	void expiresExactlySevenDaysAfterCreation() {
		LocalDateTime createdAt = LocalDateTime.of(2026, 12, 4, 23, 59, 30);

		assertEquals(LocalDateTime.of(2026, 12, 11, 23, 59, 30), ExpirationService.expiresAt(createdAt));
		assertEquals(Duration.ofDays(7), ExpirationService.LIFETIME);
	}

	@Test
	void dueAtTheExactExpiryAndAfterNotBefore() {
		assertFalse(ExpirationService.isDue(NOW.plusNanos(1), NOW));
		assertTrue(ExpirationService.isDue(NOW, NOW));
		assertTrue(ExpirationService.isDue(NOW.minusNanos(1), NOW));
		assertFalse(ExpirationService.isDue(null, NOW));
	}

	// --- sfide ----------------------------------------------------------------------

	@Test
	void challengeOneSecondBeforeExpiryStaysPending() {
		Challenge challenge = challenge(NOW.plusSeconds(1));

		assertFalse(service.expireChallenge(challenge.getId()));

		assertEquals(ChallengeStatus.PENDING, challenge.getStatus());
		assertNull(challenge.getCancelReason());
		verifyNoInteractions(sseRegistry, notificationService);
	}

	@Test
	void dueChallengeExpiresAndBothPlayersAreTold() {
		Challenge challenge = challenge(NOW);

		assertTrue(service.expireChallenge(challenge.getId()));

		assertEquals(ChallengeStatus.EXPIRED, challenge.getStatus());
		assertEquals(ChallengeCancelReason.EXPIRED, challenge.getCancelReason());
		assertEquals(NOW, challenge.getUpdatedAt());
		ChallengeEventDto event = new ChallengeEventDto(challenge.getId(), null, "EXPIRED");
		verify(sseRegistry).sendAfterCommit(CHALLENGER, "CHALLENGE_STATUS_CHANGED", event);
		verify(sseRegistry).sendAfterCommit(CHALLENGED, "CHALLENGE_STATUS_CHANGED", event);
		NotificationRefDto ref = NotificationRefDto.challenge(challenge.getId());
		verify(notificationService).notify(challenger, NotificationType.CHALLENGE_EXPIRED, challenged, ref);
		verify(notificationService).notify(challenged, NotificationType.CHALLENGE_EXPIRED, challenger, ref);
	}

	/** Job e risposta tardiva: il secondo trova la sfida già EXPIRED e non fa nulla. */
	@Test
	void secondExpiryOfTheSameChallengeChangesNothing() {
		Challenge challenge = challenge(NOW.minusMinutes(5));

		assertTrue(service.expireChallenge(challenge.getId()));
		assertFalse(service.expireChallenge(challenge.getId()));

		verify(sseRegistry, times(1)).sendAfterCommit(CHALLENGER, "CHALLENGE_STATUS_CHANGED",
				new ChallengeEventDto(challenge.getId(), null, "EXPIRED"));
		verify(sseRegistry, times(1)).sendAfterCommit(CHALLENGED, "CHALLENGE_STATUS_CHANGED",
				new ChallengeEventDto(challenge.getId(), null, "EXPIRED"));
		verify(notificationService, times(2)).notify(any(), any(), any(), any());
		verify(challengeRepo, times(1)).save(challenge);
	}

	@Test
	void playedChallengeNeverExpires() {
		Challenge challenge = challenge(NOW.minusDays(1));
		challenge.setStatus(ChallengeStatus.PLAYED);

		assertFalse(service.expireChallenge(challenge.getId()));

		assertEquals(ChallengeStatus.PLAYED, challenge.getStatus());
		verifyNoInteractions(sseRegistry, notificationService);
	}

	// --- scambi ---------------------------------------------------------------------

	@Test
	void tradeOneSecondBeforeExpiryStaysPending() {
		Trade trade = trade(NOW.plusSeconds(1));

		assertFalse(service.expireTrade(trade.getId()));

		assertEquals(TradeStatus.PENDING, trade.getStatus());
		assertNull(trade.getRespondedAt());
	}

	@Test
	void dueTradeExpiresWithAnEventToBothAndNoNotification() {
		Trade trade = trade(NOW);

		assertTrue(service.expireTrade(trade.getId()));

		assertEquals(TradeStatus.EXPIRED, trade.getStatus());
		assertEquals(NOW, trade.getRespondedAt());
		assertNull(trade.getInvalidReason());
		TradeEventDto event = new TradeEventDto(trade.getId(), "EXPIRED");
		verify(sseRegistry).sendAfterCommit(CHALLENGER, "TRADE_STATUS_CHANGED", event);
		verify(sseRegistry).sendAfterCommit(CHALLENGED, "TRADE_STATUS_CHANGED", event);
		verifyNoInteractions(notificationService);
	}

	@Test
	void secondExpiryOfTheSameTradeChangesNothing() {
		Trade trade = trade(NOW.minusHours(1));

		assertTrue(service.expireTrade(trade.getId()));
		assertFalse(service.expireTrade(trade.getId()));

		verify(sseRegistry, times(2)).sendAfterCommit(anyLong(), anyString(), any());
		verify(tradeRepo, times(1)).save(trade);
	}

	@Test
	void completedTradeNeverExpires() {
		Trade trade = trade(NOW.minusDays(1));
		trade.setStatus(TradeStatus.COMPLETED);

		assertFalse(service.expireTrade(trade.getId()));

		assertEquals(TradeStatus.COMPLETED, trade.getStatus());
		verify(sseRegistry, never()).sendAfterCommit(anyLong(), anyString(), any());
	}

	// --- elenchi e righe vecchie ----------------------------------------------------

	@Test
	void expireDueForHandlesEveryDueChallengeAndTradeOfThePlayer() {
		Challenge challenge = challenge(NOW.minusDays(1));
		Trade trade = trade(NOW.minusDays(1));
		when(challengeRepo.findDueIdsInvolving(CHALLENGER, NOW)).thenReturn(List.of(challenge.getId()));
		when(tradeRepo.findDueIdsInvolving(CHALLENGER, NOW)).thenReturn(List.of(trade.getId()));

		service.expireDueFor(CHALLENGER);

		assertEquals(ChallengeStatus.EXPIRED, challenge.getStatus());
		assertEquals(TradeStatus.EXPIRED, trade.getStatus());
	}

	@Test
	void pendingRowsWithoutExpiryGetSevenDaysFromCreation() {
		Challenge oldChallenge = challenge(null);
		oldChallenge.setCreatedAt(NOW.minusDays(10));
		Trade recentTrade = trade(null);
		recentTrade.setCreatedAt(NOW.minusDays(1));
		when(challengeRepo.findByStatusAndExpiresAtIsNull(ChallengeStatus.PENDING)).thenReturn(List.of(oldChallenge));
		when(tradeRepo.findByStatusAndExpiresAtIsNull(TradeStatus.PENDING)).thenReturn(List.of(recentTrade));

		assertEquals(2, service.backfillMissingExpiry());

		assertEquals(NOW.minusDays(3), oldChallenge.getExpiresAt());
		assertEquals(NOW.plusDays(6), recentTrade.getExpiresAt());
	}

	// --- supporto -------------------------------------------------------------------

	private Challenge challenge(LocalDateTime expiresAt) {
		Challenge challenge = new Challenge();
		challenge.setId(31L);
		challenge.setChallenger(challenger);
		challenge.setChallenged(challenged);
		challenge.setStatus(ChallengeStatus.PENDING);
		challenge.setExpiresAt(expiresAt);
		when(challengeRepo.findByIdForUpdate(31L)).thenReturn(Optional.of(challenge));
		return challenge;
	}

	private Trade trade(LocalDateTime expiresAt) {
		Trade trade = new Trade();
		trade.setId(12L);
		trade.setProposer(challenger);
		trade.setRecipient(challenged);
		trade.setStatus(TradeStatus.PENDING);
		trade.setExpiresAt(expiresAt);
		when(tradeRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(trade));
		return trade;
	}

	private static Player player(long id) {
		Player player = new Player();
		player.setId(id);
		return player;
	}
}
