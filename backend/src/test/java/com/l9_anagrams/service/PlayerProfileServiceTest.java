package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.CollectionProgressDto;
import com.l9_anagrams.dto.CollectionProgressGroupDto;
import com.l9_anagrams.dto.profile.HeadToHeadDto;
import com.l9_anagrams.dto.profile.MyProfileDto;
import com.l9_anagrams.dto.profile.PlayerStatsDto;
import com.l9_anagrams.dto.profile.PublicProfileDto;
import com.l9_anagrams.dto.profile.RecentOpponentsDto;
import com.l9_anagrams.dto.profile.ShowcaseDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;

/** Profili (§10.3, §10.4), vetrina e avversari recenti (§10.2). */
class PlayerProfileServiceTest {
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final MatchRepo matchRepo = mock(MatchRepo.class);
	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final PlayerCardService playerCardService = mock(PlayerCardService.class);
	private final PlayerProfileService service = new PlayerProfileService(playerRepo, matchRepo, challengeRepo,
			playerCardRepo, playerCardService);

	private final Player lyra = player(1L);
	private final Player maia = player(2L);
	private final Player orion = player(3L);

	@BeforeEach
	void setUp() {
		lyra.setNickName("Lyra");
		lyra.setGod(God.EFESTO);
		lyra.setSunSign(new Sign("Leone", SignType.FIRE, 8, 12));
		lyra.setCreatedAt(Instant.parse("2026-11-05T18:00:00Z"));
		lyra.setCredits(340);
		maia.setNickName("Maia");
		maia.setGod(God.POSEIDONE);
		maia.setSunSign(new Sign("Pesci", SignType.WATER, 10, 10));
		maia.setCredits(999);
		for (Player p : List.of(lyra, maia, orion)) {
			when(playerRepo.findByAppUserId(p.getId())).thenReturn(Optional.of(p));
		}
		when(playerRepo.findByNickNameIgnoreCase("maia")).thenReturn(Optional.of(maia));
		when(playerRepo.findByNickNameIgnoreCase("Lyra")).thenReturn(Optional.of(lyra));
	}

	// ------------------------------------------------------------------ statistiche

	@Test
	void statsCountEveryOutcomeFromBothSides() {
		// Da sfidante: 3 vinte, 1 persa, 1 pari. Da sfidato: 2 vinte (CHALLENGED_WIN), 4 perse, 0 pari
		when(matchRepo.countOutcomesAsChallenger(1L)).thenReturn(rows(
				MatchOutcome.CHALLENGER_WIN, 3L, MatchOutcome.CHALLENGED_WIN, 1L, MatchOutcome.DRAW, 1L));
		when(matchRepo.countOutcomesAsChallenged(1L)).thenReturn(rows(
				MatchOutcome.CHALLENGED_WIN, 2L, MatchOutcome.CHALLENGER_WIN, 4L));

		assertEquals(new PlayerStatsDto(11, 5, 5, 1), service.stats(1L));
	}

	@Test
	void statsAreZeroWithoutMatches() {
		assertEquals(PlayerStatsDto.EMPTY, service.stats(3L));
	}

	@Test
	void headToHeadIsFromTheViewerSide() {
		// Lyra sfida Maia: 2 vinte e 1 pari; Maia sfida Lyra: Maia vince 1 volta
		when(matchRepo.countOutcomesBetween(1L, 2L)).thenReturn(rows(MatchOutcome.CHALLENGER_WIN, 2L, MatchOutcome.DRAW, 1L));
		when(matchRepo.countOutcomesBetween(2L, 1L)).thenReturn(rows(MatchOutcome.CHALLENGER_WIN, 1L));

		assertEquals(new HeadToHeadDto(2, 1, 1), service.headToHead(1L, 2L));
		assertEquals(new HeadToHeadDto(1, 2, 1), service.headToHead(2L, 1L));
	}

	// ------------------------------------------------------------------ profilo personale

	@Test
	void myProfileHasSignCodeFactionJoinDateAndProgress() {
		CollectionProgressDto progress = new CollectionProgressDto(new CollectionProgressGroupDto(37, 84),
				new CollectionProgressGroupDto(2, 12));
		when(playerCardService.progress(1L)).thenReturn(progress);

		MyProfileDto profile = service.myProfile(1L);

		assertEquals("Lyra", profile.nickname());
		assertEquals("LEONE", profile.sign());
		assertEquals(God.EFESTO, profile.faction().god());
		assertEquals(SignType.FIRE, profile.faction().element());
		assertEquals(Instant.parse("2026-11-05T18:00:00Z"), profile.joinedAt());
		assertEquals(progress, profile.collection());
	}

	@Test
	void showcaseShowsOnlyCardsStillOwnedInOrder() {
		lyra.getShowcaseCardIds().addAll(List.of(25L, 9L, 101L));
		when(playerCardRepo.findOwnedCardDefinitionIds(1L)).thenReturn(List.of(9L, 101L));

		assertEquals(List.of(9L, 101L), service.myProfile(1L).showcase());
	}

	// ------------------------------------------------------------------ vetrina

	@Test
	void showcaseSavesOwnedCardsInOrder() {
		when(playerCardRepo.findOwnedCardDefinitionIds(1L)).thenReturn(List.of(9L, 25L, 101L));

		ShowcaseDto saved = service.updateShowcase(1L, new ShowcaseDto(List.of(101L, 9L)));

		assertEquals(List.of(101L, 9L), saved.cardIds());
		assertEquals(List.of(101L, 9L), lyra.getShowcaseCardIds());
		verify(playerRepo).save(lyra);
	}

	@Test
	void emptyShowcaseClearsIt() {
		lyra.getShowcaseCardIds().add(9L);

		assertEquals(List.of(), service.updateShowcase(1L, new ShowcaseDto(List.of())).cardIds());
		assertTrue(lyra.getShowcaseCardIds().isEmpty());
	}

	@Test
	void showcaseRejectsMoreThanSixCards() {
		ApiException error = assertThrows(ApiException.class,
				() -> service.updateShowcase(1L, new ShowcaseDto(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L))));

		assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
		assertEquals(ApiErrorCode.VALIDATION_ERROR, error.getCode());
		verify(playerRepo, never()).save(any());
	}

	@Test
	void showcaseRejectsDuplicates() {
		ApiException error = assertThrows(ApiException.class,
				() -> service.updateShowcase(1L, new ShowcaseDto(List.of(9L, 9L))));

		assertEquals(List.of("DUPLICATE"), error.getDetails().get("cardIds"));
		verify(playerRepo, never()).save(any());
	}

	@Test
	void showcaseRejectsCardsNotOwned() {
		lyra.getShowcaseCardIds().add(9L);
		when(playerCardRepo.findOwnedCardDefinitionIds(1L)).thenReturn(List.of(9L));

		RuleViolationException error = assertThrows(RuleViolationException.class,
				() -> service.updateShowcase(1L, new ShowcaseDto(List.of(9L, 61L))));

		assertEquals(ApiErrorCode.CARD_NOT_OWNED, error.getCode());
		assertEquals(List.of("61"), error.getViolations());
		assertEquals(List.of(9L), lyra.getShowcaseCardIds());
		verify(playerRepo, never()).save(any());
	}

	// ------------------------------------------------------------------ profilo pubblico

	@Test
	void publicProfileHasNoPrivateFields() {
		Set<String> fields = Arrays.stream(PublicProfileDto.class.getRecordComponents())
				.map(component -> component.getName())
				.collect(Collectors.toSet());

		for (String secret : List.of("credits", "email", "appUserId", "pityCounter", "collection", "cardCount",
				"deckIds", "token", "unreadNotifications", "pending")) {
			assertFalse(fields.contains(secret), secret);
		}
	}

	@Test
	void publicProfileHidesTheFactionOfAPlayerNeverFaced() {
		when(challengeRepo.findPendingIdsBetween(1L, 2L)).thenReturn(List.of(31L));

		PublicProfileDto profile = service.publicProfile(1L, "maia");

		assertEquals("Maia", profile.nickname());
		assertEquals("PESCI", profile.sign());
		assertFalse(profile.faced());
		assertNull(profile.faction());
		assertEquals(new HeadToHeadDto(0, 0, 0), profile.headToHead());
		assertEquals(31L, profile.pendingChallengeId());
		assertFalse(profile.isMe());
	}

	@Test
	void publicProfileShowsTheCurrentFactionOnceFaced() {
		when(matchRepo.existsReadyBetween(1L, 2L)).thenReturn(true);
		when(matchRepo.countOutcomesBetween(1L, 2L)).thenReturn(rows(MatchOutcome.CHALLENGER_WIN, 1L));

		PublicProfileDto profile = service.publicProfile(1L, "maia");

		assertTrue(profile.faced());
		assertEquals(God.POSEIDONE, profile.faction().god());
		assertEquals(new HeadToHeadDto(1, 0, 0), profile.headToHead());
		assertNull(profile.pendingChallengeId());
	}

	@Test
	void ownPublicProfileHasNoHeadToHead() {
		PublicProfileDto profile = service.publicProfile(1L, "Lyra");

		assertTrue(profile.isMe());
		assertNull(profile.headToHead());
		assertNull(profile.pendingChallengeId());
		assertEquals(God.EFESTO, profile.faction().god());
	}

	@Test
	void unknownNicknameIsNotFound() {
		when(playerRepo.findByNickNameIgnoreCase("ghost")).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.publicProfile(1L, "ghost"));
	}

	// ------------------------------------------------------------------ avversari recenti

	@Test
	void recentOpponentsKeepTheQueryOrderWithPendingChallenges() {
		when(matchRepo.findRecentOpponents(any(), any(Pageable.class))).thenReturn(List.of(
				new Object[] { orion, LocalDateTime.of(2026, 12, 2, 10, 0), 9L },
				new Object[] { maia, LocalDateTime.of(2026, 12, 1, 10, 0), 5L }));
		Challenge pending = new Challenge();
		pending.setId(31L);
		pending.setChallenger(lyra);
		pending.setChallenged(maia);
		when(challengeRepo.findByChallengerIdAndStatus(1L, ChallengeStatus.PENDING)).thenReturn(List.of(pending));

		RecentOpponentsDto result = service.recentOpponents(1L);

		assertEquals(List.of(3L, 2L), result.items().stream().map(item -> item.player().id()).toList());
		assertNull(result.items().get(0).pendingChallengeId());
		assertEquals(31L, result.items().get(1).pendingChallengeId());
		assertTrue(result.items().stream().allMatch(item -> item.player().faced() && !item.isMe()));
		assertEquals(God.POSEIDONE, result.items().get(1).player().faction().god());
		verify(matchRepo).findRecentOpponents(1L, org.springframework.data.domain.PageRequest.of(0, 10));
	}

	private static List<Object[]> rows(Object... values) {
		List<Object[]> rows = new java.util.ArrayList<>();
		for (int i = 0; i < values.length; i += 2) {
			rows.add(new Object[] { values[i], values[i + 1] });
		}
		return rows;
	}
}
