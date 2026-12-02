package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.NOW;
import static com.l9_anagrams.service.RewardTestData.PROPERTIES;
import static com.l9_anagrams.service.RewardTestData.periodsAt;
import static com.l9_anagrams.service.RewardTestData.player;
import static com.l9_anagrams.service.RewardTestData.result;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.CreditReason;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.PlayerRepo;

/** Crediti di fine sfida: importi, limiti anti-farming, lock e missioni solo per le sfide premiate. */
class ChallengeRewardServiceTest {

	private static final long CHALLENGER = 1L;
	private static final long CHALLENGED = 2L;
	/** La giornata di NOW nella zona configurata (UTC). */
	private static final Instant DAY_START = Instant.parse("2026-12-02T00:00:00Z");
	private static final Instant DAY_END = Instant.parse("2026-12-03T00:00:00Z");

	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final CreditTransactionRepo creditRepo = mock(CreditTransactionRepo.class);
	private final MissionService missionService = mock(MissionService.class);

	private final ChallengeRewardService service = new ChallengeRewardService(playerRepo, creditRepo, missionService,
			periodsAt(NOW), PROPERTIES);

	private final Player challenger = player(CHALLENGER);
	private final Player challenged = player(CHALLENGED);
	private final List<CreditTransaction> saved = new ArrayList<>();

	@BeforeEach
	void setUp() {
		when(playerRepo.findByForUpdate(CHALLENGER)).thenReturn(Optional.of(challenger));
		when(playerRepo.findByForUpdate(CHALLENGED)).thenReturn(Optional.of(challenged));
		when(creditRepo.save(any())).thenAnswer(invocation -> {
			saved.add(invocation.getArgument(0));
			return invocation.getArgument(0);
		});
	}

	@Test
	void winnerGetsFiveAndLoserTwo() {
		service.rewardMatch(played(MatchOutcome.CHALLENGER_WIN), result());

		assertEquals(Map.of(CHALLENGER, 5L, CHALLENGED, 2L), creditsByPlayer());
		verify(playerRepo).addCredits(CHALLENGER, 5L);
		verify(playerRepo).addCredits(CHALLENGED, 2L);
		saved.forEach(transaction -> {
			assertEquals(CreditReason.CHALLENGE, transaction.getReason());
			assertEquals(100L, transaction.getMatch().getId());
			assertEquals(NOW, transaction.getCreatedAt());
		});
	}

	@Test
	void challengedWinnerGetsFive() {
		service.rewardMatch(played(MatchOutcome.CHALLENGED_WIN), result());

		assertEquals(Map.of(CHALLENGER, 2L, CHALLENGED, 5L), creditsByPlayer());
	}

	@Test
	void drawGivesTwoEach() {
		service.rewardMatch(played(MatchOutcome.DRAW), result());

		assertEquals(Map.of(CHALLENGER, 2L, CHALLENGED, 2L), creditsByPlayer());
		verify(playerRepo).addCredits(CHALLENGER, 2L);
		verify(playerRepo).addCredits(CHALLENGED, 2L);
	}

	@Test
	void sixthChallengeOfTheDayIsNotRewarded() {
		when(creditRepo.countRewardedChallenges(CHALLENGER, DAY_START, DAY_END)).thenReturn(5L);
		when(creditRepo.countRewardedChallenges(CHALLENGED, DAY_START, DAY_END)).thenReturn(5L);

		service.rewardMatch(played(MatchOutcome.CHALLENGER_WIN), result());

		assertEquals(Map.of(), creditsByPlayer());
		verify(playerRepo, never()).addCredits(anyLong(), anyLong());
		verify(missionService, never()).advanceForMatch(any(), any(), any());
	}

	@Test
	void fifthChallengeOfTheDayIsStillRewarded() {
		when(creditRepo.countRewardedChallenges(CHALLENGER, DAY_START, DAY_END)).thenReturn(4L);

		service.rewardMatch(played(MatchOutcome.CHALLENGER_WIN), result());

		verify(playerRepo).addCredits(CHALLENGER, 5L);
	}

	@Test
	void secondChallengeAgainstTheSameOpponentIsNotRewarded() {
		// Il conteggio è per coppia di giocatori, chiunque dei due abbia lanciato la sfida precedente:
		// lo sfidante di oggi era lo sfidato della prima sfida e viceversa
		when(creditRepo.countRewardedAgainst(CHALLENGER, CHALLENGED, DAY_START, DAY_END)).thenReturn(1L);
		when(creditRepo.countRewardedAgainst(CHALLENGED, CHALLENGER, DAY_START, DAY_END)).thenReturn(1L);

		service.rewardMatch(played(MatchOutcome.CHALLENGER_WIN), result());

		assertEquals(Map.of(), creditsByPlayer());
		verify(playerRepo, never()).addCredits(anyLong(), anyLong());
	}

	@Test
	void sameMatchCanBeRewardedForOnlyOnePlayer() {
		// Lo sfidato ha già 5 sfide premiate oggi, lo sfidante no
		when(creditRepo.countRewardedChallenges(CHALLENGED, DAY_START, DAY_END)).thenReturn(5L);

		Match match = played(MatchOutcome.CHALLENGED_WIN);
		service.rewardMatch(match, result());

		assertEquals(Map.of(CHALLENGER, 2L), creditsByPlayer());
		verify(playerRepo).addCredits(CHALLENGER, 2L);
		verify(playerRepo, never()).addCredits(eq(CHALLENGED), anyLong());
		verify(missionService).advanceForMatch(eq(challenger), eq(match), any());
		verify(missionService, never()).advanceForMatch(eq(challenged), any(), any());
	}

	@Test
	void missionCreditsAreAddedWithTheChallengeCredits() {
		when(missionService.advanceForMatch(eq(challenger), any(), any())).thenReturn(10L);

		service.rewardMatch(played(MatchOutcome.CHALLENGER_WIN), result());

		verify(playerRepo).addCredits(CHALLENGER, 15L);
		verify(playerRepo).addCredits(CHALLENGED, 2L);
	}

	@Test
	void locksBothPlayersInIdOrderBeforeCounting() {
		Player high = player(7L);
		Player low = player(3L);
		when(playerRepo.findByForUpdate(7L)).thenReturn(Optional.of(high));
		when(playerRepo.findByForUpdate(3L)).thenReturn(Optional.of(low));

		service.rewardMatch(RewardTestData.match(200L, high, low, MatchOutcome.CHALLENGER_WIN), result());

		InOrder order = inOrder(playerRepo, creditRepo);
		order.verify(playerRepo).findByForUpdate(3L);
		order.verify(playerRepo).findByForUpdate(7L);
		order.verify(creditRepo).countRewardedChallenges(eq(7L), any(), any());
	}

	private Match played(MatchOutcome outcome) {
		return RewardTestData.match(100L, challenger, challenged, outcome);
	}

	private Map<Long, Long> creditsByPlayer() {
		return saved.stream().collect(Collectors.toMap(t -> t.getPlayer().getId(), CreditTransaction::getAmount));
	}
}
