package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.NOW;
import static com.l9_anagrams.service.RewardTestData.PROPERTIES;
import static com.l9_anagrams.service.RewardTestData.match;
import static com.l9_anagrams.service.RewardTestData.mission;
import static com.l9_anagrams.service.RewardTestData.periodsAt;
import static com.l9_anagrams.service.RewardTestData.player;
import static com.l9_anagrams.service.RewardTestData.result;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.l9_anagrams.dto.home.ProgressDto;
import com.l9_anagrams.dto.mission.MissionCompletedEventDto;
import com.l9_anagrams.dto.mission.MissionsResponseDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.PlayerMissionProgress;
import com.l9_anagrams.entity.SeasonAscendantGrant;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.CreditReason;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.MissionDefinitionRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerMissionProgressRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.SeasonAscendantGrantRepo;
import com.l9_anagrams.repo.SignRepo;

/** Avanzamento e completamento delle missioni, Ascendente della stagione, tavola delle missioni. */
class MissionServiceTest {

	private static final long PLAYER_ID = 1L;
	private static final long OPPONENT_ID = 2L;
	private static final long ASCENDANT_ID = 85L;
	/** NOW è mercoledì 2 dicembre 2026: settimana dal 30 novembre, stagione del Sagittario dal 22 novembre. */
	private static final LocalDate WEEK_START = LocalDate.of(2026, 11, 30);
	private static final LocalDate SEASON_START = LocalDate.of(2026, 11, 22);

	private final MissionDefinitionRepo missionRepo = mock(MissionDefinitionRepo.class);
	private final PlayerMissionProgressRepo progressRepo = mock(PlayerMissionProgressRepo.class);
	private final CreditTransactionRepo creditRepo = mock(CreditTransactionRepo.class);
	private final SeasonAscendantGrantRepo grantRepo = mock(SeasonAscendantGrantRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final SignRepo signRepo = mock(SignRepo.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final NatalDeckService natalDeckService = mock(NatalDeckService.class);

	private final Player player = player(PLAYER_ID);
	private final Match match = match(100L, player, player(OPPONENT_ID), MatchOutcome.CHALLENGER_WIN);
	private final MatchFacts winner = MatchFacts.forChallenger(match, result());

	/** Il "DB": righe di avanzamento, crediti e Ascendenti salvati. */
	private final List<PlayerMissionProgress> progressRows = new ArrayList<>();
	private final List<CreditTransaction> credits = new ArrayList<>();
	private final List<SeasonAscendantGrant> grants = new ArrayList<>();

	@BeforeEach
	void setUp() {
		when(progressRepo.findByPlayerIdAndMissionIdAndPeriodStart(anyLong(), anyLong(), any()))
				.thenAnswer(invocation -> progressRows.stream()
						.filter(row -> row.getPlayer().getId().equals(invocation.getArgument(0))
								&& row.getMission().getId().equals(invocation.getArgument(1))
								&& row.getPeriodStart().equals(invocation.getArgument(2)))
						.findFirst());
		when(progressRepo.save(any())).thenAnswer(invocation -> {
			PlayerMissionProgress row = invocation.getArgument(0);
			if (row.getId() == null) {
				row.setId((long) progressRows.size() + 1);
				progressRows.add(row);
			}
			return row;
		});
		when(progressRepo.findByPlayerIdAndPeriodStartIn(eq(PLAYER_ID), any())).thenAnswer(invocation -> List.copyOf(progressRows));
		when(creditRepo.save(any())).thenAnswer(invocation -> {
			credits.add(invocation.getArgument(0));
			return invocation.getArgument(0);
		});
		when(creditRepo.findRewardedMatches(eq(PLAYER_ID), any(), any())).thenReturn(List.of(match));
		when(grantRepo.existsByPlayerIdAndSeasonStart(anyLong(), any())).thenAnswer(invocation -> grants.stream()
				.anyMatch(grant -> grant.getPlayer().getId().equals(invocation.getArgument(0))
						&& grant.getSeasonStart().equals(invocation.getArgument(1))));
		when(grantRepo.save(any())).thenAnswer(invocation -> {
			grants.add(invocation.getArgument(0));
			return invocation.getArgument(0);
		});
		when(playerCardRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(playerRepo.findByForUpdate(PLAYER_ID)).thenReturn(Optional.of(player));

		Sign sagittario = new Sign("Sagittario", SignType.FIRE, 10, 10);
		sagittario.setId(9L);
		when(signRepo.findByName("Sagittario")).thenReturn(Optional.of(sagittario));
		CardDefinition ascendant = new CardDefinition(sagittario, "asc-sagittario");
		ascendant.setId(ASCENDANT_ID);
		when(cardDefinitionRepo.findBySignIdAndPlanetIsNull(9L)).thenReturn(Optional.of(ascendant));
	}

	@Test
	void missionIsCompletedOncePerPeriodWithoutDuplicateCredits() {
		MissionDefinition winOne = mission(1L, MissionPeriod.DAILY, MissionType.WIN_CHALLENGES, 1, 5);
		activeMissions(winOne);
		MissionService service = serviceAt(NOW);

		assertEquals(5, service.advanceForMatch(player, match, winner));
		assertEquals(0, service.advanceForMatch(player, match, winner));

		assertEquals(1, progressRows.size());
		PlayerMissionProgress row = progressRows.get(0);
		assertEquals(1, row.getProgress());
		assertEquals(NOW, row.getCompletedAt());
		assertEquals(match, row.getCompletedByMatch());
		assertEquals(1, credits.size());
		assertEquals(CreditReason.MISSION, credits.get(0).getReason());
		assertEquals(5L, credits.get(0).getAmount());
		assertEquals(row, credits.get(0).getMissionProgress());
		verify(sseRegistry, times(1)).send(eq(PLAYER_ID), eq("MISSION_COMPLETED"), any());
	}

	@Test
	void partialProgressGivesNoCreditsAndIsCappedAtTarget() {
		MissionDefinition damage = mission(2L, MissionPeriod.WEEKLY, MissionType.DEAL_PV_DAMAGE, 10, 5);
		activeMissions(damage);
		MissionService service = serviceAt(NOW);

		assertEquals(0, service.advanceForMatch(player, match, winner)); // 7 danni
		assertEquals(7, progressRows.get(0).getProgress());
		assertTrue(credits.isEmpty());

		assertEquals(5, service.advanceForMatch(player, match, winner)); // 14 → 10
		assertEquals(10, progressRows.get(0).getProgress());
		assertEquals(WEEK_START, progressRows.get(0).getPeriodStart());
	}

	@Test
	void newPeriodStartsFromZeroWithANewRow() {
		MissionDefinition weekly = mission(3L, MissionPeriod.WEEKLY, MissionType.WIN_CHALLENGES, 1, 20);
		activeMissions(weekly);

		assertEquals(20, serviceAt(NOW).advanceForMatch(player, match, winner));
		// Lunedì successivo: nuova settimana, nuova riga, nuova ricompensa
		assertEquals(20, serviceAt(Instant.parse("2026-12-07T00:00:00Z")).advanceForMatch(player, match, winner));

		assertEquals(2, progressRows.size());
		assertEquals(WEEK_START, progressRows.get(0).getPeriodStart());
		assertEquals(LocalDate.of(2026, 12, 7), progressRows.get(1).getPeriodStart());
		assertEquals(2, credits.size());
	}

	@Test
	void seasonAscendantIsGrantedOncePerSeason() {
		MissionDefinition special = mission(4L, MissionPeriod.SPECIAL_WEEKLY, MissionType.WIN_WITH_SEASON_ELEMENT, 1, 30);
		activeMissions(special);

		// Il mazzo del vincitore è di Fuoco, come il Sagittario
		assertEquals(30, serviceAt(NOW).advanceForMatch(player, match, winner));
		// Settimana dopo, stessa stagione: di nuovo 30 crediti, ma niente secondo Ascendente
		assertEquals(30, serviceAt(Instant.parse("2026-12-09T10:00:00Z")).advanceForMatch(player, match, winner));

		verify(playerCardRepo, times(1)).save(any(PlayerCard.class));
		assertEquals(1, grants.size());
		assertEquals(SEASON_START, grants.get(0).getSeasonStart());
		assertEquals(ASCENDANT_ID, grants.get(0).getCardDefinition().getId());
		assertEquals(match, grants.get(0).getMatch());

		ArgumentCaptor<Object> events = ArgumentCaptor.forClass(Object.class);
		verify(sseRegistry, times(2)).send(eq(PLAYER_ID), eq("MISSION_COMPLETED"), events.capture());
		assertEquals(ASCENDANT_ID, ((MissionCompletedEventDto) events.getAllValues().get(0)).ascendantCardId());
		assertNull(((MissionCompletedEventDto) events.getAllValues().get(1)).ascendantCardId());
	}

	@Test
	void distinctOpponentsCountsOnlyNewOpponentsInThePeriod() {
		MissionDefinition opponents = mission(5L, MissionPeriod.WEEKLY, MissionType.DISTINCT_OPPONENTS, 5, 15);
		activeMissions(opponents);
		MissionService service = serviceAt(NOW);

		service.advanceForMatch(player, match, winner); // solo la partita corrente: avversario nuovo
		assertEquals(1, progressRows.get(0).getProgress());

		// Un'altra sfida premiata contro lo stesso avversario in settimana (lanciata da lui)
		Match earlier = match(50L, player(OPPONENT_ID), player, MatchOutcome.DRAW);
		when(creditRepo.findRewardedMatches(eq(PLAYER_ID), any(), any())).thenReturn(List.of(earlier, match));
		service.advanceForMatch(player, match, winner);
		assertEquals(1, progressRows.get(0).getProgress());
	}

	@Test
	void inactiveOrExpiredMissionsDoNotAdvance() {
		MissionDefinition expired = mission(6L, MissionPeriod.DAILY, MissionType.PLAY_CHALLENGES, 1, 5);
		expired.setValidTo(LocalDate.of(2026, 12, 1));
		MissionDefinition future = mission(7L, MissionPeriod.DAILY, MissionType.PLAY_CHALLENGES, 1, 5);
		future.setValidFrom(LocalDate.of(2026, 12, 3));
		activeMissions(expired, future);

		assertEquals(0, serviceAt(NOW).advanceForMatch(player, match, winner));
		assertTrue(progressRows.isEmpty());
	}

	@Test
	void replaySeenAdvancesWatchReplaysAndCreditsOnce() {
		MissionDefinition watch = mission(8L, MissionPeriod.DAILY, MissionType.WATCH_REPLAYS, 1, 2);
		MissionDefinition play = mission(9L, MissionPeriod.DAILY, MissionType.PLAY_CHALLENGES, 1, 5);
		activeMissions(watch, play);
		MissionService service = serviceAt(NOW);

		service.onReplaySeen(PLAYER_ID);
		service.onReplaySeen(PLAYER_ID);

		verify(playerRepo, times(1)).addCredits(PLAYER_ID, 2L);
		assertEquals(1, progressRows.size());
		assertNull(progressRows.get(0).getCompletedByMatch());
		// Guardare un Rotolo non fa avanzare le missioni sulle partite, e una partita non fa avanzare WATCH_REPLAYS
		assertEquals(8L, progressRows.get(0).getMission().getId());
		assertEquals(5, serviceAt(NOW).advanceForMatch(player, match, winner));
		assertEquals(2, progressRows.size());
		assertEquals(9L, progressRows.get(1).getMission().getId());
	}

	@Test
	void replaySeenWithoutWatchMissionsDoesNothing() {
		activeMissions(mission(9L, MissionPeriod.DAILY, MissionType.PLAY_CHALLENGES, 1, 5));

		serviceAt(NOW).onReplaySeen(PLAYER_ID);

		verify(playerRepo, never()).findByForUpdate(anyLong());
		verify(playerRepo, never()).addCredits(anyLong(), anyLong());
	}

	@Test
	void missionsBoardShowsEveryPeriod() {
		MissionDefinition d1 = mission(1L, MissionPeriod.DAILY, MissionType.PLAY_CHALLENGES, 3, 5);
		MissionDefinition d2 = mission(2L, MissionPeriod.DAILY, MissionType.WIN_CHALLENGES, 1, 5);
		MissionDefinition w1 = mission(3L, MissionPeriod.WEEKLY, MissionType.WIN_CHALLENGES, 10, 20);
		MissionDefinition s1 = mission(4L, MissionPeriod.SPECIAL_WEEKLY, MissionType.WIN_WITH_SEASON_ELEMENT, 3, 30);
		MissionDefinition m1 = mission(5L, MissionPeriod.MONTHLY, MissionType.WIN_CHALLENGES, 20, 100);
		activeMissions(d1, d2, w1, s1, m1);
		MissionService service = serviceAt(NOW);
		service.advanceForMatch(player, match, winner);
		when(creditRepo.countRewardedChallenges(eq(PLAYER_ID), any(), any())).thenReturn(7L);

		MissionsResponseDto board = service.getMissions(PLAYER_ID);

		assertEquals(Instant.parse("2026-12-03T00:00:00Z"), board.daily().renewsAt());
		assertEquals(2, board.daily().items().size());
		assertEquals(new ProgressDto(1, 3), board.daily().items().get(0).progress());
		assertFalse(board.daily().items().get(0).completed());
		assertTrue(board.daily().items().get(1).completed());
		assertEquals(Instant.parse("2026-12-07T00:00:00Z"), board.weekly().renewsAt());
		assertEquals(new ProgressDto(1, 10), board.weekly().items().get(0).progress());
		assertEquals("SAGITTARIO", board.special().ascendantOfSeason());
		assertEquals(30, board.special().reward());
		assertFalse(board.special().completed());
		assertFalse(board.special().ascendantClaimed());
		assertEquals(Instant.parse("2027-01-01T00:00:00Z"), board.monthly().renewsAt());
		assertEquals(new ProgressDto(1, 20), board.monthly().items().get(0).progress());
		// Mai oltre il limite giornaliero
		assertEquals(new ProgressDto(5, 5), board.rewardedChallenges());
		assertEquals(new ProgressDto(1, 2), service.dailyMissionsToday(PLAYER_ID));
	}

	private void activeMissions(MissionDefinition... missions) {
		when(missionRepo.findByActiveTrueOrderBySortOrderAscIdAsc()).thenReturn(List.of(missions));
	}

	private MissionService serviceAt(Instant now) {
		return new MissionService(missionRepo, progressRepo, creditRepo, grantRepo, playerRepo, playerCardRepo,
				cardDefinitionRepo, signRepo, new SunSignCalculator(), periodsAt(now), PROPERTIES, sseRegistry,
				natalDeckService);
	}
}
