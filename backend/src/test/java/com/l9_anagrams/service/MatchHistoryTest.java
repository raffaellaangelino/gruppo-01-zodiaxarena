package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import com.l9_anagrams.dto.match.MatchHistoryDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.MatchResult;
import com.l9_anagrams.enums.MatchStatus;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

/** GET /api/matches (§8.1): spoiler, esito dal payload salvato, filtri e cursore. */
class MatchHistoryTest {
	private static final LocalDateTime AT = LocalDateTime.of(2026, 11, 10, 21, 0);
	/** Lo sfidante (A) vince per KO al round 9 con 4 PV; lo sfidato (B) resta a 0. */
	private static final String PAYLOAD = """
			{"seed": 1, "outcome": "PLAYER_A_WINS", "reason": "KO", "playerAPv": 4, "playerBPv": 0,
			 "roundsPlayed": 9, "log": []}""";

	private final MatchRepo matchRepo = mock(MatchRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final MatchService service = new MatchService(matchRepo, mock(ChallengeRepo.class), playerRepo,
			mock(MissionService.class));

	private final Player lyra = player(1L);
	private final Player maia = player(2L);

	@BeforeEach
	void setUp() {
		maia.setGod(God.POSEIDONE);
		lyra.setGod(God.EFESTO);
		when(playerRepo.findById(1L)).thenReturn(Optional.of(lyra));
		when(playerRepo.findById(2L)).thenReturn(Optional.of(maia));
	}

	@Test
	void unseenMatchHasNoSpoilers() {
		Match match = match(88L, lyra, maia, AT, null, null);
		stubHistory(1L, List.of(match));

		MatchHistoryDto.Item item = service.history(1L, null, null, null, null).items().get(0);

		assertEquals(88L, item.id());
		assertFalse(item.seen());
		assertNull(item.result());
		assertNull(item.endReason());
		assertNull(item.finalHp());
		assertNull(item.rounds());
		assertEquals(2L, item.opponent().id());
		assertTrue(item.opponent().faced());
		assertEquals(God.POSEIDONE, item.opponent().faction().god());
	}

	@Test
	void seenMatchShowsThePersistedResultFromTheViewerSide() {
		// Lyra è lo sfidante (A) e l'ha vista; Maia (B) l'ha vista anche lei
		Match match = match(88L, lyra, maia, AT, AT.plusHours(1), AT.plusHours(2));
		stubHistory(1L, List.of(match));
		stubHistory(2L, List.of(match));

		MatchHistoryDto.Item forLyra = service.history(1L, null, null, null, null).items().get(0);
		MatchHistoryDto.Item forMaia = service.history(2L, null, null, null, null).items().get(0);

		assertTrue(forLyra.seen());
		assertEquals(MatchResult.WIN, forLyra.result());
		assertEquals("KO", forLyra.endReason());
		assertEquals(new MatchHistoryDto.FinalHp(4, 0), forLyra.finalHp());
		assertEquals(9, forLyra.rounds());
		assertEquals(2L, forLyra.opponent().id());

		assertEquals(MatchResult.LOSS, forMaia.result());
		assertEquals(new MatchHistoryDto.FinalHp(0, 4), forMaia.finalHp());
		assertEquals(1L, forMaia.opponent().id());
	}

	@Test
	void seenIsPerViewer() {
		Match match = match(88L, lyra, maia, AT, AT.plusHours(1), null);
		stubHistory(1L, List.of(match));
		stubHistory(2L, List.of(match));

		assertTrue(service.history(1L, null, null, null, null).items().get(0).seen());
		assertFalse(service.history(2L, null, null, null, null).items().get(0).seen());
	}

	@Test
	void drawFromBothSides() {
		Match match = match(88L, lyra, maia, AT, AT, AT);
		match.setOutcome(MatchOutcome.DRAW);
		stubHistory(2L, List.of(match));

		assertEquals(MatchResult.DRAW, service.history(2L, null, null, null, null).items().get(0).result());
	}

	@Test
	void filtersArePassedToTheQueryForTheViewerOnly() {
		stubHistory(2L, List.of());

		service.history(2L, "win", 1L, null, 5);

		// WIN per chi guarda: da sfidante CHALLENGER_WIN, da sfidato CHALLENGED_WIN; limite + 1 per sapere se c'è altro
		verify(matchRepo).findHistory(eq(2L), eq(true), eq(1L), eq(true),
				eq(MatchOutcome.CHALLENGER_WIN), eq(MatchOutcome.CHALLENGED_WIN),
				eq(false), any(), anyLong(), eq(org.springframework.data.domain.PageRequest.of(0, 6)));
	}

	@Test
	void lossFilterSwapsTheOutcomes() {
		stubHistory(1L, List.of());

		service.history(1L, "LOSS", null, null, null);

		verify(matchRepo).findHistory(eq(1L), eq(false), isNull(), eq(true),
				eq(MatchOutcome.CHALLENGED_WIN), eq(MatchOutcome.CHALLENGER_WIN),
				eq(false), any(), anyLong(), eq(org.springframework.data.domain.PageRequest.of(0, 21)));
	}

	@Test
	void cursorKeepsTimestampAndIdOfTheLastRowSoTiesAreNotLostOrRepeated() {
		// Tre partite con lo stesso completedAt: pagine da 2
		Match first = match(12L, lyra, maia, AT, null, null);
		Match second = match(11L, lyra, maia, AT, null, null);
		Match third = match(10L, lyra, maia, AT, null, null);
		when(matchRepo.findHistory(eq(1L), anyBoolean(), any(), anyBoolean(), any(), any(),
				eq(false), any(), anyLong(), any(Pageable.class))).thenReturn(List.of(first, second, third));
		when(matchRepo.findHistory(eq(1L), anyBoolean(), any(), anyBoolean(), any(), any(),
				eq(true), eq(AT), eq(11L), any(Pageable.class))).thenReturn(List.of(third));

		MatchHistoryDto page1 = service.history(1L, null, null, null, 2);
		assertEquals(List.of(12L, 11L), page1.items().stream().map(MatchHistoryDto.Item::id).toList());
		assertNotNull(page1.nextCursor());

		MatchHistoryDto page2 = service.history(1L, null, null, page1.nextCursor(), 2);
		assertEquals(List.of(10L), page2.items().stream().map(MatchHistoryDto.Item::id).toList());
		assertNull(page2.nextCursor());
	}

	@Test
	void invalidParametersAreValidationErrors() {
		assertThrows(IllegalArgumentException.class, () -> service.history(1L, "WON", null, null, null));
		assertThrows(IllegalArgumentException.class, () -> service.history(1L, null, null, "not-a-cursor!", null));
		assertThrows(IllegalArgumentException.class, () -> service.history(1L, null, null, null, 0));
		assertThrows(IllegalArgumentException.class, () -> service.history(1L, null, null, null, 51));
	}

	private void stubHistory(Long viewerId, List<Match> rows) {
		when(matchRepo.findHistory(eq(viewerId), anyBoolean(), any(), anyBoolean(), any(), any(),
				anyBoolean(), any(), anyLong(), any(Pageable.class))).thenReturn(rows);
	}

	private static Match match(long id, Player challenger, Player challenged, LocalDateTime completedAt,
			LocalDateTime challengerReadAt, LocalDateTime challengedReadAt) {
		Challenge challenge = new Challenge();
		challenge.setChallenger(challenger);
		challenge.setChallenged(challenged);
		challenge.setChallengerReadAt(challengerReadAt);
		challenge.setChallengedReadAt(challengedReadAt);
		Match match = new Match();
		match.setId(id);
		match.setChallenge(challenge);
		match.setChallenger(challenger);
		match.setChallenged(challenged);
		match.setStatus(MatchStatus.READY);
		match.setOutcome(MatchOutcome.CHALLENGER_WIN);
		match.setEnginePayload(PAYLOAD);
		match.setCompletedAt(completedAt);
		return match;
	}
}
