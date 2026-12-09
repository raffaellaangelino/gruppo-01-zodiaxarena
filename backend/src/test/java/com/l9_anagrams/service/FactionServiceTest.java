package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.faction.FactionDto;
import com.l9_anagrams.dto.faction.FactionInfoDto;
import com.l9_anagrams.dto.faction.PlayerFactionResponseDto;
import com.l9_anagrams.dto.faction.PlayerFactionResponseDto.DeckImpactDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.OnboardingStep;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.PlayerRepo;

class FactionServiceTest {

	private static final long PLAYER_ID = 7L;
	/** Lune piene (UTC) calcolate da LunarCalendar, verificate in LunarCalendarTest. */
	private static final Instant FULL_MOON_NOV = Instant.parse("2026-11-24T14:53:33Z");
	private static final Instant FULL_MOON_DEC = Instant.parse("2026-12-24T01:28:15Z");
	private static final Instant FULL_MOON_JAN = Instant.parse("2027-01-22T12:17:22Z");
	private static final Duration WINDOW = Duration.ofHours(72);

	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-03T10:00:00Z"));
	private final FactionService service = new FactionService(playerRepo, deckRepo, new LunarCalendar(clock));

	private final Player player = new Player();

	@BeforeEach
	void setUp() {
		player.setId(PLAYER_ID);
		when(playerRepo.findByForUpdate(PLAYER_ID)).thenReturn(Optional.of(player));
		when(playerRepo.findById(PLAYER_ID)).thenReturn(Optional.of(player));
		when(deckRepo.findByPlayerId(PLAYER_ID)).thenReturn(List.of());
	}

	private void onboarded(God god) {
		player.setGod(god);
		player.setOnboardingStep(null);
	}

	// --- prima scelta ----------------------------------------------------------------

	@Test
	void firstChoiceIsAllowedOutsideTheWindow() {
		player.setOnboardingStep(OnboardingStep.FACTION);

		service.chooseFaction(PLAYER_ID, God.POSEIDONE);

		assertEquals(God.POSEIDONE, player.getGod());
		assertNull(player.getOnboardingStep());
		assertNull(player.getFactionChangedAt());
		assertTrue(player.getLastGodChange() != null);
	}

	@Test
	void firstChoiceInsideTheWindowDoesNotUseTheChange() {
		clock.set(FULL_MOON_DEC.plusSeconds(60));
		player.setOnboardingStep(OnboardingStep.FACTION);

		service.chooseFaction(PLAYER_ID, God.POSEIDONE);
		assertFalse(service.getFaction(PLAYER_ID).changedThisCycle());

		service.chooseFaction(PLAYER_ID, God.EFESTO);
		assertEquals(God.EFESTO, player.getGod());
		assertTrue(service.getFaction(PLAYER_ID).changedThisCycle());
	}

	// --- cambio ----------------------------------------------------------------------

	@Test
	void changeOutsideTheWindowIsRejected() {
		onboarded(God.EFESTO);

		ConflictException error = assertThrows(ConflictException.class,
				() -> service.chooseFaction(PLAYER_ID, God.POSEIDONE));

		assertEquals(ApiErrorCode.FACTION_WINDOW_CLOSED, error.getCode());
		assertEquals(God.EFESTO, player.getGod());
	}

	@Test
	void windowBoundaries() {
		onboarded(God.EFESTO);

		clock.set(FULL_MOON_DEC.minusNanos(1));
		assertEquals(ApiErrorCode.FACTION_WINDOW_CLOSED,
				assertThrows(ConflictException.class, () -> service.chooseFaction(PLAYER_ID, God.ERA)).getCode());

		clock.set(FULL_MOON_DEC.plus(WINDOW));
		assertEquals(ApiErrorCode.FACTION_WINDOW_CLOSED,
				assertThrows(ConflictException.class, () -> service.chooseFaction(PLAYER_ID, God.ERA)).getCode());

		clock.set(FULL_MOON_DEC.plus(WINDOW).minusNanos(1)); // ultimo istante valido
		service.chooseFaction(PLAYER_ID, God.ERA);
		assertEquals(God.ERA, player.getGod());
	}

	@Test
	void changeAtTheFullMoonInstantIsAllowed() {
		onboarded(God.EFESTO);
		clock.set(FULL_MOON_DEC);

		service.chooseFaction(PLAYER_ID, God.DEMETRA);

		assertEquals(God.DEMETRA, player.getGod());
		assertEquals(FULL_MOON_DEC, player.getFactionChangedAt());
	}

	@Test
	void secondChangeInTheSameCycleIsRejected() {
		onboarded(God.EFESTO);
		clock.set(FULL_MOON_DEC.plusSeconds(3600));
		service.chooseFaction(PLAYER_ID, God.POSEIDONE);

		clock.advance(Duration.ofHours(1));
		ConflictException error = assertThrows(ConflictException.class,
				() -> service.chooseFaction(PLAYER_ID, God.ERA));

		assertEquals(ApiErrorCode.FACTION_ALREADY_CHANGED, error.getCode());
		assertEquals(God.POSEIDONE, player.getGod());
	}

	@Test
	void changeIsAllowedAgainInTheNextCycle() {
		onboarded(God.EFESTO);
		clock.set(FULL_MOON_DEC.plusSeconds(3600));
		service.chooseFaction(PLAYER_ID, God.POSEIDONE);

		clock.set(FULL_MOON_JAN);
		service.chooseFaction(PLAYER_ID, God.ERA);

		assertEquals(God.ERA, player.getGod());
		assertEquals(FULL_MOON_JAN, player.getFactionChangedAt());
	}

	@Test
	void choosingTheCurrentGodChangesNothing() {
		onboarded(God.EFESTO);
		clock.set(FULL_MOON_DEC.plusSeconds(60));

		service.chooseFaction(PLAYER_ID, God.EFESTO);

		assertNull(player.getFactionChangedAt());
		service.chooseFaction(PLAYER_ID, God.ERA); // il cambio del ciclo è ancora disponibile
		assertEquals(God.ERA, player.getGod());
	}

	@Test
	void changeDoesNotTouchExistingChallengeSnapshots() {
		onboarded(God.EFESTO);
		ChallengeDeckSnapshot snapshot = new ChallengeDeckSnapshot();
		snapshot.setGod(player.getGod()); // come ChallengeDeckService alla creazione della sfida

		clock.set(FULL_MOON_DEC.plusSeconds(60));
		service.chooseFaction(PLAYER_ID, God.POSEIDONE);

		assertEquals(God.EFESTO, snapshot.getGod());
	}

	// --- lettura ---------------------------------------------------------------------

	@Test
	void closedWindowShowsTheNextOne() {
		onboarded(God.EFESTO);

		PlayerFactionResponseDto dto = service.getFaction(PLAYER_ID);

		assertEquals(new FactionDto(God.EFESTO, SignType.FIRE), dto.current());
		assertFalse(dto.window().open());
		assertEquals(FULL_MOON_DEC, dto.window().opensAt());
		assertEquals(FULL_MOON_DEC.plus(WINDOW), dto.window().closesAt());
		assertFalse(dto.changedThisCycle());
	}

	@Test
	void openWindowShowsTheCurrentOne() {
		onboarded(God.EFESTO);
		clock.set(FULL_MOON_DEC.plus(Duration.ofHours(10)));

		PlayerFactionResponseDto dto = service.getFaction(PLAYER_ID);

		assertTrue(dto.window().open());
		assertEquals(FULL_MOON_DEC, dto.window().opensAt());
		assertEquals(FULL_MOON_DEC.plus(WINDOW), dto.window().closesAt());
	}

	@Test
	void changedThisCycleStaysTrueAfterTheWindowUntilTheNextFullMoon() {
		onboarded(God.EFESTO);
		clock.set(FULL_MOON_DEC.plusSeconds(60));
		service.chooseFaction(PLAYER_ID, God.POSEIDONE);

		clock.set(FULL_MOON_JAN.minusSeconds(1));
		assertTrue(service.getFaction(PLAYER_ID).changedThisCycle());
		clock.set(FULL_MOON_JAN);
		assertFalse(service.getFaction(PLAYER_ID).changedThisCycle());
	}

	@Test
	void changeInThePreviousCycleDoesNotCount() {
		onboarded(God.EFESTO);
		player.setFactionChangedAt(FULL_MOON_NOV.minusSeconds(1));

		assertFalse(service.getFaction(PLAYER_ID).changedThisCycle());
	}

	@Test
	void factionIsNullBeforeTheFirstChoice() {
		player.setOnboardingStep(OnboardingStep.FACTION);

		assertNull(service.getFaction(PLAYER_ID).current());
	}

	@Test
	void deckImpactCountsCreaturesOfEachGodElementPerDeck() {
		Deck fire = deck(2L, "Cielo di Fuoco", SignType.FIRE, SignType.FIRE, SignType.FIRE, SignType.WATER,
				SignType.WATER, SignType.EARTH, SignType.AIR);
		Deck water = deck(1L, "Cielo d'Acqua", SignType.WATER, SignType.WATER, SignType.WATER, SignType.WATER,
				SignType.WATER, SignType.WATER, SignType.AIR);
		when(deckRepo.findByPlayerId(PLAYER_ID)).thenReturn(List.of(fire, water));
		onboarded(God.EFESTO);

		List<DeckImpactDto> impact = service.getFaction(PLAYER_ID).deckImpact();

		assertEquals(List.of(1L, 2L), impact.stream().map(DeckImpactDto::deckId).toList());
		assertEquals(Map.of(God.EFESTO, 0, God.POSEIDONE, 6, God.DEMETRA, 0, God.ERA, 1), impact.get(0).creatures());
		assertEquals(Map.of(God.EFESTO, 3, God.POSEIDONE, 2, God.DEMETRA, 1, God.ERA, 1), impact.get(1).creatures());
		assertEquals("Cielo di Fuoco", impact.get(1).name());
	}

	@Test
	void factionsListHasTheFourGodsWithTheRulebookBonuses() {
		assertEquals(List.of(
				new FactionInfoDto(God.EFESTO, SignType.FIRE, 2, 0),
				new FactionInfoDto(God.POSEIDONE, SignType.WATER, 0, 3),
				new FactionInfoDto(God.DEMETRA, SignType.EARTH, 1, 1),
				new FactionInfoDto(God.ERA, SignType.AIR, 1, 1)),
				service.listFactions());
	}

	private Deck deck(Long id, String name, SignType... elements) {
		Deck deck = new Deck();
		deck.setId(id);
		deck.setName(name);
		for (SignType element : elements) {
			CardDefinition card = new CardDefinition();
			card.setSign(new Sign("segno", element, 5, 5));
			deck.getPlayerCards().add(new PlayerCard(player, card));
		}
		return deck;
	}
}
