package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.NOW;
import static com.l9_anagrams.service.RewardTestData.PROPERTIES;
import static com.l9_anagrams.service.RewardTestData.periodsAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.mission.natal.NatalDeckCardDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckCompletedEventDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckRequestDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckResponseDto;
import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.NatalChart;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.CreditReason;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.NatalChartRepo;
import com.l9_anagrams.repo.OwnedPlanetSign;
import com.l9_anagrams.repo.PlanetRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.SignRepo;

class NatalDeckServiceTest {
	private static final long PLAYER_ID = 7L;
	/** 3 maggio 2001: Toro. */
	private static final LocalDate BIRTH = LocalDate.of(2001, 5, 3);
	private static final LocalTime TIME = LocalTime.of(14, 30);

	private final NatalChartRepo chartRepo = mock(NatalChartRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final PlanetRepo planetRepo = mock(PlanetRepo.class);
	private final SignRepo signRepo = mock(SignRepo.class);
	private final CreditTransactionRepo creditRepo = mock(CreditTransactionRepo.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final NatalChartCalculator calculator = new NatalChartCalculator();

	private final NatalDeckService service = new NatalDeckService(chartRepo, playerRepo, playerCardRepo,
			cardDefinitionRepo, planetRepo, signRepo, creditRepo, calculator, new SunSignCalculator(),
			periodsAt(NOW), PROPERTIES, sseRegistry);

	private final Map<String, Planet> planets = new HashMap<>();
	private final Map<String, Sign> signs = new HashMap<>();
	private final List<OwnedPlanetSign> owned = new ArrayList<>();
	private final Player player = RewardTestData.player(PLAYER_ID);
	private NatalChart saved;

	@BeforeEach
	void setUp() {
		long id = 1;
		for (String name : List.of("Sole", "Luna", "Mercurio", "Venere", "Marte", "Giove", "Saturno")) {
			Planet planet = new Planet(name, PlanetTier.COMMON, 1, 1);
			planet.setId(id++);
			planets.put(name, planet);
		}
		id = 1;
		for (String name : NatalChartCalculator.SIGNS) {
			Sign sign = new Sign(name, SignType.FIRE, 0, 0);
			sign.setId(id++);
			signs.put(name, sign);
		}
		player.setSunSign(signs.get("Toro"));
		player.setCredits(100);

		when(planetRepo.findByName(anyString())).thenAnswer(inv -> Optional.ofNullable(planets.get(inv.getArgument(0))));
		when(signRepo.findByName(anyString())).thenAnswer(inv -> Optional.ofNullable(signs.get(inv.getArgument(0))));
		when(signRepo.findAll()).thenAnswer(inv -> List.copyOf(signs.values()));
		when(playerRepo.findById(PLAYER_ID)).thenReturn(Optional.of(player));
		when(playerRepo.findByForUpdate(PLAYER_ID)).thenReturn(Optional.of(player));
		when(playerCardRepo.findOwnedPlanetSigns(PLAYER_ID)).thenAnswer(inv -> List.copyOf(owned));
		when(cardDefinitionRepo.findByPlanetIdAndSignId(any(), any())).thenReturn(Optional.empty());
		when(cardDefinitionRepo.findBySignIdAndPlanetIsNull(any())).thenReturn(Optional.empty());
		when(chartRepo.existsByPlayerId(PLAYER_ID)).thenAnswer(inv -> saved != null);
		when(chartRepo.findByPlayerId(PLAYER_ID)).thenAnswer(inv -> Optional.ofNullable(saved));
		when(chartRepo.save(any())).thenAnswer(inv -> saved = inv.getArgument(0));
	}

	@Test
	void getBeforeSetupIsNotConfigured() {
		NatalDeckResponseDto response = service.get(PLAYER_ID);

		assertThat(response.configured()).isFalse();
		assertThat(response.reward()).isEqualTo(200);
		assertThat(response.cards()).isEmpty();
	}

	@Test
	void previewComputesEightCardsWithoutSaving() {
		NatalDeckResponseDto response = service.preview(PLAYER_ID, request(TIME, "toro"));

		assertThat(response.configured()).isFalse();
		assertThat(response.cards()).hasSize(8);
		assertThat(response.cards().get(0)).isEqualTo(new NatalDeckCardDto("SOLE", "TORO", null, false));
		assertThat(response.cards().get(7)).isEqualTo(new NatalDeckCardDto(null, "TORO", null, false));
		Map<String, String> expected = calculator.planetSigns(BIRTH, TIME);
		for (int i = 0; i < NatalChartCalculator.PLANETS.size(); i++) {
			String planet = NatalChartCalculator.PLANETS.get(i);
			assertThat(response.cards().get(i + 1).planet()).isEqualTo(planet.toUpperCase());
			assertThat(response.cards().get(i + 1).sign()).isEqualTo(expected.get(planet).toUpperCase());
		}
		verify(chartRepo, never()).save(any());
	}

	@Test
	void birthDateMustGiveTheRegisteredSunSign() {
		NatalDeckRequestDto otherSign = new NatalDeckRequestDto(LocalDate.of(2001, 8, 3), null, "TORO");

		assertThatThrownBy(() -> service.setup(PLAYER_ID, otherSign))
				.isInstanceOfSatisfying(ApiException.class, e -> {
					assertThat(e.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
					assertThat(e.getCode()).isEqualTo(ApiErrorCode.BIRTH_DATE_MISMATCH);
				});
		verify(chartRepo, never()).save(any());
	}

	@Test
	void unknownAscendantIsRejected() {
		assertThatThrownBy(() -> service.setup(PLAYER_ID, request(TIME, "Ofiuco")))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void setupSavesTargetsOnceAndCannotBeChanged() {
		NatalDeckResponseDto response = service.setup(PLAYER_ID, request(null, "LEONE"));

		assertThat(response.configured()).isTrue();
		assertThat(response.timeKnown()).isFalse();
		assertThat(response.completed()).isFalse();
		assertThat(response.progress().total()).isEqualTo(8);
		assertThat(saved.getTargets()).hasSize(8);
		assertThat(saved.getTargets().get(7).getPlanet()).isNull();
		assertThat(saved.getTargets().get(7).getSign().getName()).isEqualTo("Leone");

		assertThatThrownBy(() -> service.setup(PLAYER_ID, request(TIME, "TORO")))
				.isInstanceOfSatisfying(ConflictException.class,
						e -> assertThat(e.getCode()).isEqualTo(ApiErrorCode.NATAL_CHART_ALREADY_SET));
	}

	@Test
	void missingCardMeansNoReward() {
		service.setup(PLAYER_ID, request(TIME, "TORO"));
		ownAllTargets();
		owned.remove(owned.size() - 1);

		assertThat(service.checkCompletion(PLAYER_ID)).isZero();
		assertThat(service.get(PLAYER_ID).progress().done()).isEqualTo(7);
		assertThat(player.getCredits()).isEqualTo(100);
		verify(creditRepo, never()).save(any());
	}

	@Test
	void completingTheCollectionRewardsOnlyOnce() {
		service.setup(PLAYER_ID, request(TIME, "TORO"));
		ownAllTargets();

		assertThat(service.checkCompletion(PLAYER_ID)).isEqualTo(200);
		assertThat(service.checkCompletion(PLAYER_ID)).isZero();

		assertThat(player.getCredits()).isEqualTo(300);
		assertThat(saved.getCompletedAt()).isEqualTo(NOW);
		verify(creditRepo, times(1)).save(any(CreditTransaction.class));
		verify(creditRepo).save(org.mockito.ArgumentMatchers.<CreditTransaction>argThat(
				tx -> tx.getReason() == CreditReason.NATAL_DECK && tx.getAmount() == 200 && tx.getNatalChart() == saved));
		verify(sseRegistry, times(1)).send(eq(PLAYER_ID), eq(NatalDeckService.EVENT_NATAL_DECK_COMPLETED),
				eq(new NatalDeckCompletedEventDto(200)));

		NatalDeckResponseDto response = service.get(PLAYER_ID);
		assertThat(response.completed()).isTrue();
		assertThat(response.progress().done()).isEqualTo(8);
	}

	@Test
	void setupRewardsAtOnceWhenTheCardsAreAlreadyOwned() {
		// Il giocatore possiede già tutte le carte possibili: qualunque cielo esca è completo
		planets.values().forEach(planet -> signs.values()
				.forEach(sign -> owned.add(new OwnedPlanetSign(planet.getId(), sign.getId()))));
		signs.values().forEach(sign -> owned.add(new OwnedPlanetSign(null, sign.getId())));

		NatalDeckResponseDto response = service.setup(PLAYER_ID, request(TIME, "TORO"));

		assertThat(response.completed()).isTrue();
		assertThat(player.getCredits()).isEqualTo(300);
	}

	@Test
	void checkCompletionWithoutNatalDeckDoesNothing() {
		assertThat(service.checkCompletion(PLAYER_ID)).isZero();
		verify(playerRepo, never()).findByForUpdate(any());
	}

	private void ownAllTargets() {
		saved.getTargets().forEach(target -> owned.add(new OwnedPlanetSign(
				target.getPlanet() == null ? null : target.getPlanet().getId(), target.getSign().getId())));
	}

	private static NatalDeckRequestDto request(LocalTime time, String ascendant) {
		return new NatalDeckRequestDto(BIRTH, time, ascendant);
	}
}
