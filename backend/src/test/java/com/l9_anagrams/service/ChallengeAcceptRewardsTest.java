package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.JSON;
import static com.l9_anagrams.service.RewardTestData.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.ChallengeItemDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.exception.EngineClientException;
import com.l9_anagrams.integration.engine.mapper.ChallengeEngineMapper;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

import tools.jackson.databind.JsonNode;

/** ChallengeService.accept: i crediti si assegnano solo se l'engine dà un esito valido. */
class ChallengeAcceptRewardsTest {

	private static final long CHALLENGE_ID = 10L;

	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final MatchRepo matchRepo = mock(MatchRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final ChallengeDeckService deckService = mock(ChallengeDeckService.class);
	private final EngineClient engineClient = mock(EngineClient.class);
	private final ChallengeEngineMapper engineMapper = mock(ChallengeEngineMapper.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final ChallengeRewardService rewardService = mock(ChallengeRewardService.class);
	private final CreditTransactionRepo creditRepo = mock(CreditTransactionRepo.class);
	private final NotificationService notificationService = mock(NotificationService.class);

	private final ChallengeService service = new ChallengeService(challengeRepo, matchRepo, playerRepo, deckService,
			engineClient, engineMapper, sseRegistry, notificationService, rewardService, creditRepo,
			mock(ExpirationService.class));

	private final Player challenger = player(1L);
	private final Player challenged = player(2L);
	private final Challenge challenge = new Challenge();

	@BeforeEach
	void setUp() {
		challenge.setId(CHALLENGE_ID);
		challenge.setChallenger(challenger);
		challenge.setChallenged(challenged);
		challenge.setStatus(ChallengeStatus.PENDING);
		challenge.setChallengerDeckSnapshot(new ChallengeDeckSnapshot());
		challenge.setCreatedAt(LocalDateTime.now());
		when(playerRepo.findById(2L)).thenReturn(Optional.of(challenged));
		when(challengeRepo.findByIdAndChallengedIdForUpdate(CHALLENGE_ID, 2L)).thenReturn(Optional.of(challenge));
		when(deckService.snapshotOwnedDeck(eq(challenged), anyLong())).thenReturn(new ChallengeDeckSnapshot());
		when(matchRepo.save(any())).thenAnswer(invocation -> {
			Match match = invocation.getArgument(0);
			match.setId(100L);
			return match;
		});
	}

	@Test
	void playedChallengeIsRewardedBeforeNotifications() {
		JsonNode result = JSON.readTree("{\"seed\": 7, \"outcome\": \"PLAYER_B_WINS\", \"reason\": \"KO\", \"log\": []}");
		when(engineClient.playMatch(any(), any(), any())).thenReturn(result);

		service.accept(2L, CHALLENGE_ID, 5L);

		InOrder order = inOrder(rewardService, sseRegistry, notificationService);
		order.verify(rewardService).rewardMatch(any(Match.class), eq(result));
		order.verify(sseRegistry).sendAfterCommit(eq(1L), eq("MATCH_READY"), any());
		order.verify(notificationService).notify(eq(challenger), eq(NotificationType.MATCH_READY), eq(challenged), any());
		assertEquals(ChallengeStatus.PLAYED, challenge.getStatus());
	}

	@Test
	void failedEngineGivesNoCreditsAndNoMissionProgress() {
		when(engineClient.playMatch(any(), any(), any()))
				.thenThrow(new EngineClientException(HttpStatus.SERVICE_UNAVAILABLE, null, "Engine is unavailable"));

		assertThrows(ApiException.class, () -> service.accept(2L, CHALLENGE_ID, 5L));

		verify(rewardService, never()).rewardMatch(any(), any());
		verify(playerRepo, never()).addCredits(anyLong(), anyLong());
		assertEquals(ChallengeStatus.PENDING, challenge.getStatus());
	}

	@Test
	void invalidEngineResponseGivesNoCredits() {
		when(engineClient.playMatch(any(), any(), any())).thenReturn(JSON.readTree("{\"seed\": 7}"));

		assertThrows(ApiException.class, () -> service.accept(2L, CHALLENGE_ID, 5L));

		verify(rewardService, never()).rewardMatch(any(), any());
	}

	@Test
	void listMarksChallengesRewardedForTheViewer() {
		Match rewardedMatch = new Match();
		rewardedMatch.setId(100L);
		rewardedMatch.setOutcome(MatchOutcome.DRAW);
		challenge.setStatus(ChallengeStatus.PLAYED);
		challenge.setMatch(rewardedMatch);
		Challenge other = new Challenge();
		other.setId(11L);
		other.setChallenger(challenger);
		other.setChallenged(player(3L));
		other.setStatus(ChallengeStatus.PENDING);
		when(playerRepo.findByAppUserEmail("p1@test.it")).thenReturn(Optional.of(challenger));
		when(challengeRepo.findByChallengerIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(challenge, other));
		when(creditRepo.findRewardedMatchIds(1L, List.of(100L))).thenReturn(List.of(100L));

		List<ChallengeItemDto> items = service.list("p1@test.it", "SENT").items();

		assertTrue(items.get(0).rewarded());
		assertFalse(items.get(1).rewarded());
	}
}
