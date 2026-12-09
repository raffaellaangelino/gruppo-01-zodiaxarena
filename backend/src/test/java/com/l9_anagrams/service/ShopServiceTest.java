package com.l9_anagrams.service;

import static com.l9_anagrams.service.PackTestData.COSTELLAZIONE;
import static com.l9_anagrams.service.PackTestData.LAUNCH_ODDS;
import static com.l9_anagrams.service.PackTestData.LUNA_PIENA;
import static com.l9_anagrams.service.PackTestData.ZENIT;
import static com.l9_anagrams.service.PackTestData.creatures;
import static com.l9_anagrams.service.PackTestData.odds;
import static com.l9_anagrams.service.PackTestData.pack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.shop.PackOpeningResponseDto;
import com.l9_anagrams.dto.shop.PackOpeningResponseDto.OpenedCardDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto.PackDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.entity.PackOpening;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.PackGuarantee;
import com.l9_anagrams.enums.PackPurchaseLimit;
import com.l9_anagrams.enums.PackUnavailableReason;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PackOpeningRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;

class ShopServiceTest {

	private static final long PLAYER_ID = 1L;

	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final PackDefinitionRepo packDefinitionRepo = mock(PackDefinitionRepo.class);
	private final PackOpeningRepo packOpeningRepo = mock(PackOpeningRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);

	/** Ciclo lunare del 3/12/2026: luna piena 2026-11-24T14:53:33Z → 2026-12-24T01:28:15Z. */
	private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
	private static final Instant NEXT_FULL_MOON = Instant.parse("2026-12-24T01:28:15Z");

	private final MutableClock clock = new MutableClock(NOW);
	private final LunarCalendar lunarCalendar = new LunarCalendar(clock);
	private final ShopService shop = new ShopService(playerRepo, packDefinitionRepo, packOpeningRepo,
			cardDefinitionRepo, playerCardRepo, new PackDrawer(), new SplittableRandom(42), lunarCalendar,
			mock(NatalDeckService.class));

	private final Player player = new Player();
	private final PackDefinition costellazione = pack("COSTELLAZIONE", 100, COSTELLAZIONE, LAUNCH_ODDS);
	private final AtomicReference<PackOpening> saved = new AtomicReference<>();

	@BeforeEach
	void setUp() {
		player.setId(PLAYER_ID);
		player.setCredits(450);
		player.setPityCounter(3);
		when(playerRepo.findByForUpdate(PLAYER_ID)).thenReturn(Optional.of(player));
		when(packDefinitionRepo.findByCodeAndActiveTrue("COSTELLAZIONE")).thenReturn(Optional.of(costellazione));
		when(cardDefinitionRepo.findByActiveTrue()).thenReturn(allCards(PackTestData.launchCatalog()));
		when(playerCardRepo.findOwnedCardDefinitionIds(PLAYER_ID)).thenReturn(List.of());
		when(playerCardRepo.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
		// Il "DB" delle aperture: findBy... restituisce quella salvata con save
		when(packOpeningRepo.findByPlayerIdAndIdempotencyKey(eq(PLAYER_ID), anyString()))
				.thenAnswer(invocation -> Optional.ofNullable(saved.get())
						.filter(opening -> opening.getIdempotencyKey().equals(invocation.getArgument(1))));
		when(packOpeningRepo.save(any())).thenAnswer(invocation -> {
			PackOpening opening = invocation.getArgument(0);
			opening.setId(501L);
			saved.set(opening);
			return opening;
		});
	}

	@Test
	void purchaseChargesCreditsAndSavesOpening() {
		PackOpeningResponseDto response = shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1");

		assertEquals(501L, response.openingId());
		assertEquals(5, response.cards().size());
		assertEquals(350, response.balance());
		assertEquals(350, player.getCredits());
		assertEquals(response.sunCounter().done(), player.getPityCounter());
		assertEquals(10, response.sunCounter().total());
		// Ogni carta pescata riporta il valore di riciclo della sua rarità
		java.util.Map<Long, CardRarity> rarityById = new java.util.HashMap<>();
		PackTestData.launchCatalog().forEach((rarity, cards) -> cards.forEach(c -> rarityById.put(c.getId(), rarity)));
		response.cards().forEach(card ->
				assertEquals(rarityById.get(card.cardId()).getRecycleValue(), card.recycleValue()));
		verify(playerCardRepo).saveAll(any());
	}

	@Test
	void sameIdempotencyKeyDoesNotBuyTwice() {
		PackOpeningResponseDto first = shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1");
		PackOpeningResponseDto second = shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1");

		assertEquals(first, second);
		assertEquals(350, player.getCredits());
		verify(playerCardRepo, times(1)).saveAll(any());
		verify(packOpeningRepo, times(1)).save(any());
	}

	@Test
	void sameIdempotencyKeyForAnotherPackIsAConflict() {
		shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1");
		ConflictException error = assertThrows(ConflictException.class,
				() -> shop.purchase(PLAYER_ID, "ZENIT", "key-1"));
		assertEquals(ApiErrorCode.CONFLICT, error.getCode());
	}

	@Test
	void insufficientCreditsChangesNothing() {
		player.setCredits(60);
		ConflictException error = assertThrows(ConflictException.class,
				() -> shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1"));

		assertEquals(ApiErrorCode.INSUFFICIENT_CREDITS, error.getCode());
		assertEquals(60, player.getCredits());
		assertEquals(3, player.getPityCounter());
		verify(playerCardRepo, never()).saveAll(any());
		verify(packOpeningRepo, never()).save(any());
	}

	@Test
	void missingIdempotencyKeyIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> shop.purchase(PLAYER_ID, "COSTELLAZIONE", " "));
		assertThrows(IllegalArgumentException.class, () -> shop.purchase(PLAYER_ID, "COSTELLAZIONE", null));
		verify(playerRepo, never()).findByForUpdate(anyLong());
	}

	@Test
	void secondCopyInTheSamePackIsNotNew() {
		// Un solo tipo di Comune e di Rara: le tre Comuni sono la stessa carta, Rara e Stella pure
		long[] ids = { 100 };
		List<CardDefinition> catalog = new ArrayList<>();
		catalog.addAll(creatures(PlanetTier.COMMON, 1, ids));
		catalog.addAll(creatures(PlanetTier.RARE, 1, ids));
		when(cardDefinitionRepo.findByActiveTrue()).thenReturn(catalog);
		PackDefinition alwaysRare = pack("COSTELLAZIONE", 100, COSTELLAZIONE, odds("1", "0", "0", "0"));
		when(packDefinitionRepo.findByCodeAndActiveTrue("COSTELLAZIONE")).thenReturn(Optional.of(alwaysRare));

		List<Boolean> isNew = shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1").cards().stream()
				.map(OpenedCardDto::isNew)
				.toList();

		assertEquals(List.of(true, false, false, true, false), isNew);
	}

	@Test
	void ownedCardIsNotNew() {
		when(playerCardRepo.findOwnedCardDefinitionIds(PLAYER_ID))
				.thenReturn(allCards(PackTestData.launchCatalog()).stream().map(CardDefinition::getId).toList());

		shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1").cards()
				.forEach(card -> assertEquals(false, card.isNew()));
	}

	@Test
	void guaranteesComeFromSlots() {
		assertEquals(List.of(PackGuarantee.SUN_WITHIN_10_STARS, PackGuarantee.NO_DUPLICATE_EPIC_LEGENDARY),
				ShopService.guarantees(costellazione));
		// Zenit: solo Stelle, nessuno slot fisso garantito
		assertEquals(List.of(PackGuarantee.SUN_WITHIN_10_STARS, PackGuarantee.NO_DUPLICATE_EPIC_LEGENDARY),
				ShopService.guarantees(pack("ZENIT", 300, ZENIT, LAUNCH_ODDS)));
		assertEquals(List.of(PackGuarantee.SUN_WITHIN_10_STARS, PackGuarantee.NO_DUPLICATE_EPIC_LEGENDARY,
				PackGuarantee.EPIC, PackGuarantee.ASCENDANT),
				ShopService.guarantees(pack("LUNA_PIENA", 600, LUNA_PIENA, LAUNCH_ODDS)));
	}

	@Test
	void unavailabilityReasons() {
		Instant now = NOW;
		LunarCycle cycle = lunarCalendar.cycleAt(now);
		assertNull(ShopService.unavailability(costellazione, player, now, cycle, null));

		player.setCredits(99);
		assertEquals(PackUnavailableReason.INSUFFICIENT_CREDITS,
				ShopService.unavailability(costellazione, player, now, cycle, null).reason());

		Instant release = now.plus(3, ChronoUnit.DAYS);
		costellazione.setReleasedAt(release);
		ShopService.Unavailability notReleased = ShopService.unavailability(costellazione, player, now, cycle, null);
		assertEquals(PackUnavailableReason.NOT_YET_RELEASED, notReleased.reason());
		assertEquals(release, notReleased.availableAgainAt());
	}

	@Test
	void notYetReleasedCannotBeBought() {
		costellazione.setReleasedAt(NOW.plus(1, ChronoUnit.DAYS));
		ConflictException error = assertThrows(ConflictException.class,
				() -> shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1"));
		assertEquals(ApiErrorCode.NOT_YET_RELEASED, error.getCode());
		assertEquals(450, player.getCredits());
	}

	@Test
	void wrongStarOddsAreAConfigurationError() {
		PackDefinition broken = pack("COSTELLAZIONE", 100, COSTELLAZIONE, odds("0.50", "0.30", "0.08", "0.02"));
		when(packDefinitionRepo.findByCodeAndActiveTrue("COSTELLAZIONE")).thenReturn(Optional.of(broken));
		assertThrows(IllegalStateException.class, () -> shop.purchase(PLAYER_ID, "COSTELLAZIONE", "key-1"));
		verify(playerCardRepo, never()).saveAll(any());
	}

	// --- Luna Piena: una volta per ciclo lunare ---------------------------------------

	private PackDefinition lunaPiena() {
		PackDefinition luna = pack("LUNA_PIENA", 600, LUNA_PIENA, LAUNCH_ODDS);
		luna.setPurchaseLimit(PackPurchaseLimit.ONCE_PER_LUNAR_CYCLE);
		when(packDefinitionRepo.findByCodeAndActiveTrue("LUNA_PIENA")).thenReturn(Optional.of(luna));
		// l'ultima apertura salvata (il "DB" del test ne tiene una sola)
		when(packOpeningRepo.findFirstByPlayerIdAndPackIdOrderByOpenedAtDesc(PLAYER_ID, luna.getId()))
				.thenAnswer(invocation -> Optional.ofNullable(saved.get()));
		player.setCredits(5000);
		return luna;
	}

	@Test
	void lunaPienaSecondPurchaseInTheSameCycleIsRejected() {
		lunaPiena();
		shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1");
		assertEquals(NOW, saved.get().getOpenedAt());
		long balance = player.getCredits();

		clock.set(NEXT_FULL_MOON.minusSeconds(1)); // ultimo istante del ciclo
		ApiException error = assertThrows(ApiException.class,
				() -> shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-2"));

		assertEquals(HttpStatus.CONFLICT, error.getStatus());
		assertEquals(ApiErrorCode.LIMIT_REACHED, error.getCode());
		assertEquals(List.of(NEXT_FULL_MOON.toString()), error.getDetails().get("availableAgainAt"));
		assertEquals(balance, player.getCredits());
		verify(packOpeningRepo, times(1)).save(any());
	}

	@Test
	void lunaPienaIsAvailableAgainAtTheNextFullMoon() {
		lunaPiena();
		shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1");

		clock.set(NEXT_FULL_MOON);
		PackOpeningResponseDto second = shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-2");

		assertEquals(12, second.cards().size());
		verify(packOpeningRepo, times(2)).save(any());
	}

	@Test
	void lunaPienaRetryWithTheSameKeyReturnsTheSameOpening() {
		lunaPiena();
		PackOpeningResponseDto first = shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1");
		PackOpeningResponseDto retry = shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1");

		assertEquals(first, retry);
		verify(packOpeningRepo, times(1)).save(any());
	}

	@Test
	void failedLunaPienaPurchaseDoesNotUseTheLimit() {
		lunaPiena();
		player.setCredits(100);
		ConflictException error = assertThrows(ConflictException.class,
				() -> shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1"));
		assertEquals(ApiErrorCode.INSUFFICIENT_CREDITS, error.getCode());

		player.setCredits(5000);
		PackOpeningResponseDto opened = shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-2");
		assertEquals(12, opened.cards().size());
	}

	@Test
	void lunaPienaOpenedInThePreviousCycleDoesNotCount() {
		PackDefinition luna = lunaPiena();
		PackOpening old = new PackOpening();
		old.setPack(luna);
		old.setIdempotencyKey("old");
		old.setOpenedAt(Instant.parse("2026-11-24T14:53:32Z")); // 1 secondo prima della luna piena
		saved.set(old);

		assertEquals(12, shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1").cards().size());
	}

	@Test
	void limitIsCheckedAfterLockingThePlayer() {
		PackDefinition luna = lunaPiena();
		shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1");

		InOrder order = inOrder(playerRepo, packOpeningRepo);
		order.verify(playerRepo).findByForUpdate(PLAYER_ID);
		order.verify(packOpeningRepo).findFirstByPlayerIdAndPackIdOrderByOpenedAtDesc(PLAYER_ID, luna.getId());
	}

	@Test
	void packListShowsLimitReachedUntilTheNextFullMoon() {
		PackDefinition luna = lunaPiena();
		when(playerRepo.findById(PLAYER_ID)).thenReturn(Optional.of(player));
		when(packDefinitionRepo.findByActiveTrueOrderBySortOrderAsc()).thenReturn(List.of(costellazione, luna));
		shop.purchase(PLAYER_ID, "LUNA_PIENA", "key-1");

		List<PackDto> packs = shop.listPacks(PLAYER_ID).packs();

		assertTrue(packs.get(0).available());
		PackDto lunaDto = packs.get(1);
		assertEquals(PackPurchaseLimit.ONCE_PER_LUNAR_CYCLE, lunaDto.limit());
		assertFalse(lunaDto.available());
		assertEquals(PackUnavailableReason.LIMIT_REACHED, lunaDto.unavailableReason());
		assertEquals(NEXT_FULL_MOON, lunaDto.availableAgainAt());

		clock.set(NEXT_FULL_MOON);
		assertTrue(shop.listPacks(PLAYER_ID).packs().get(1).available());
	}

	private static List<CardDefinition> allCards(java.util.Map<?, List<CardDefinition>> catalog) {
		return catalog.values().stream().flatMap(List::stream).toList();
	}
}
