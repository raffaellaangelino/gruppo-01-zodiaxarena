package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.MatchResponseDto;
import com.l9_anagrams.dto.mission.MatchRewardsDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.MatchStatus;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

/** POST /api/matches/{id}/seen fa avanzare WATCH_REPLAYS solo la prima volta; GET mostra le ricompense. */
class MatchSeenMissionsTest {

	private final MatchRepo matchRepo = mock(MatchRepo.class);
	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final MissionService missionService = mock(MissionService.class);

	private final MatchService service = new MatchService(matchRepo, challengeRepo, playerRepo, missionService);

	private final Player challenger = player(1L);
	private final Player challenged = player(2L);
	private final Match match = new Match();

	@BeforeEach
	void setUp() {
		Challenge challenge = new Challenge();
		challenge.setChallenger(challenger);
		challenge.setChallenged(challenged);
		match.setId(100L);
		match.setChallenge(challenge);
		match.setChallenger(challenger);
		match.setChallenged(challenged);
		match.setStatus(MatchStatus.READY);
		match.setEnginePayload("{\"outcome\": \"DRAW\", \"log\": []}");
		ChallengeDeckSnapshot deck = new ChallengeDeckSnapshot();
		deck.setGod(God.ERA);
		match.setChallengerDeckSnapshot(deck);
		match.setChallengedDeckSnapshot(deck);
		when(playerRepo.findById(2L)).thenReturn(Optional.of(challenged));
		when(matchRepo.findByIdAndParticipant(100L, 2L)).thenReturn(Optional.of(match));
	}

	@Test
	void firstSeenAdvancesReplayMissionsOnlyOnce() {
		service.markSeen(2L, 100L);
		service.markSeen(2L, 100L);

		verify(missionService, times(1)).onReplaySeen(2L);
	}

	@Test
	void seenByTheOtherPlayerAdvancesTheirMissions() {
		when(playerRepo.findById(1L)).thenReturn(Optional.of(challenger));
		when(matchRepo.findByIdAndParticipant(100L, 1L)).thenReturn(Optional.of(match));

		service.markSeen(1L, 100L);

		verify(missionService).onReplaySeen(1L);
		verify(missionService, never()).onReplaySeen(2L);
	}

	@Test
	void matchShowsTheViewerRewards() {
		MatchRewardsDto rewards = new MatchRewardsDto(2, List.of(new MatchRewardsDto.CompletedMissionDto(1L, "Gioca 3 sfide", 5)), null);
		when(missionService.rewardsFor(2L, 100L)).thenReturn(rewards);

		MatchResponseDto dto = service.get(2L, 100L);

		assertEquals("B", dto.me());
		assertEquals(rewards, dto.rewards());
		verify(missionService, never()).onReplaySeen(anyLong());
	}
}
