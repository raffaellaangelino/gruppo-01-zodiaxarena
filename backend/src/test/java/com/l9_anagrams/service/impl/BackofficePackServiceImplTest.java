package com.l9_anagrams.service.impl;

import static com.l9_anagrams.service.impl.BackofficeTestData.oneCardPerRarity;
import static com.l9_anagrams.service.impl.BackofficeTestData.pack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.l9_anagrams.dto.backoffice.BackofficePackCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficePackSlotDto;
import com.l9_anagrams.dto.backoffice.BackofficePackStarOddsDto;
import com.l9_anagrams.dto.backoffice.BackofficePackUpdateDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.PackPurchaseLimit;
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PackOpeningRepo;
import com.l9_anagrams.repo.PackSlotRepo;
import com.l9_anagrams.repo.PackStarOddsRepo;
import com.l9_anagrams.service.BackofficeAuditLogger;

class BackofficePackServiceImplTest {
	private final PackDefinitionRepo packRepo = mock(PackDefinitionRepo.class);
	private final PackSlotRepo slotRepo = mock(PackSlotRepo.class);
	private final PackStarOddsRepo oddsRepo = mock(PackStarOddsRepo.class);
	private final PackOpeningRepo openingRepo = mock(PackOpeningRepo.class);
	private final CardDefinitionRepo cardRepo = mock(CardDefinitionRepo.class);
	private final BackofficeAuditLogger audit = mock(BackofficeAuditLogger.class);

	private final BackofficePackServiceImpl service =
			new BackofficePackServiceImpl(packRepo, slotRepo, oddsRepo, openingRepo, cardRepo, audit);

	private static final List<BackofficePackSlotDto> SLOTS = List.of(
			new BackofficePackSlotDto(1, PackSlotType.COMMON),
			new BackofficePackSlotDto(2, PackSlotType.STAR));
	private static final List<BackofficePackStarOddsDto> ODDS = List.of(
			new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("0.7")),
			new BackofficePackStarOddsDto(CardRarity.EPIC, new BigDecimal("0.3")));

	@BeforeEach
	void setUp() {
		when(cardRepo.findByActiveTrue()).thenReturn(oneCardPerRarity());
		when(packRepo.save(any())).thenAnswer(invocation -> {
			PackDefinition pack = invocation.getArgument(0);
			if (pack.getId() == null) {
				pack.setId(99L);
			}
			return pack;
		});
	}

	private static BackofficePackCreateDto create(String code, List<BackofficePackSlotDto> slots,
			List<BackofficePackStarOddsDto> odds) {
		return new BackofficePackCreateDto(code, "Test", null, 120, PackPurchaseLimit.NONE, null, true, 1, slots, odds);
	}

	private static BackofficePackUpdateDto update(String code, List<BackofficePackSlotDto> slots,
			List<BackofficePackStarOddsDto> odds) {
		return new BackofficePackUpdateDto(code, "Test", null, 120, PackPurchaseLimit.NONE, null, true, 1, slots, odds);
	}

	private static ApiErrorCode codeOf(Runnable action) {
		return assertThrows(ConflictException.class, action::run).getCode();
	}

	@Test
	void createNormalizesTheCodeAndAudits() {
		service.create(create(" test_pack ", SLOTS, ODDS));

		verify(packRepo).existsByCode("TEST_PACK");
		verify(audit).record(any(), any(), any(), any());
	}

	@Test
	void takenCodeIsPackCodeTaken() {
		when(packRepo.existsByCode("ZENIT")).thenReturn(true);
		assertEquals(ApiErrorCode.PACK_CODE_TAKEN, codeOf(() -> service.create(create("zenit", SLOTS, ODDS))));
	}

	@Test
	void updateToTheCodeOfAnotherPackIsPackCodeTaken() {
		PackDefinition own = pack(4L, "TEST_PACK", List.of(PackSlotType.COMMON), List.of());
		PackDefinition other = pack(2L, "ZENIT", List.of(PackSlotType.COMMON), List.of());
		when(packRepo.findById(4L)).thenReturn(Optional.of(own));
		when(packRepo.findByCode("ZENIT")).thenReturn(Optional.of(other));

		assertEquals(ApiErrorCode.PACK_CODE_TAKEN, codeOf(() -> service.update(4L, update("ZENIT", SLOTS, ODDS))));
	}

	@Test
	void oddsMustSumToOne() {
		List<BackofficePackStarOddsDto> half = List.of(
				new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("0.5")));
		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION, codeOf(() -> service.create(create("T", SLOTS, half))));
	}

	@Test
	void duplicateSlotNumbersAndRaritiesAreInvalid() {
		List<BackofficePackSlotDto> duplicateSlots = List.of(
				new BackofficePackSlotDto(1, PackSlotType.COMMON), new BackofficePackSlotDto(1, PackSlotType.RARE));
		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION,
				codeOf(() -> service.create(create("T", duplicateSlots, List.of()))));

		List<BackofficePackStarOddsDto> duplicateOdds = List.of(
				new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("0.5")),
				new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("0.5")));
		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION,
				codeOf(() -> service.create(create("T", SLOTS, duplicateOdds))));
	}

	@Test
	void oddsWithoutAStarSlotAreInvalid() {
		List<BackofficePackSlotDto> noStar = List.of(new BackofficePackSlotDto(1, PackSlotType.COMMON));
		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION, codeOf(() -> service.create(create("T", noStar, ODDS))));
	}

	@Test
	void rarityWithoutActiveCardsIsInvalid() {
		List<CardDefinition> noLegendary = oneCardPerRarity().stream()
				.filter(card -> CardRarity.of(card) != CardRarity.LEGENDARY)
				.toList();
		when(cardRepo.findByActiveTrue()).thenReturn(noLegendary);

		// Slot fisso Leggendario
		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION, codeOf(() -> service.create(create("T",
				List.of(new BackofficePackSlotDto(1, PackSlotType.LEGENDARY)), List.of()))));
		// Leggendaria raggiungibile dalla Stella
		List<BackofficePackStarOddsDto> withLegendary = List.of(
				new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("0.9")),
				new BackofficePackStarOddsDto(CardRarity.LEGENDARY, new BigDecimal("0.1")));
		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION,
				codeOf(() -> service.create(create("T", SLOTS, withLegendary))));
		// Con probabilità 0 la Leggendaria non esce: va bene
		List<BackofficePackStarOddsDto> zeroLegendary = List.of(
				new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("1")),
				new BackofficePackStarOddsDto(CardRarity.LEGENDARY, BigDecimal.ZERO));
		service.create(create("T", SLOTS, zeroLegendary));
	}

	@Test
	void updateDeletesAndFlushesTheOldConfigurationBeforeInsertingTheNewOne() {
		PackDefinition existing = pack(1L, "COSTELLAZIONE", List.of(PackSlotType.COMMON, PackSlotType.STAR),
				List.of(CardRarity.RARE, CardRarity.EPIC));
		when(packRepo.findById(1L)).thenReturn(Optional.of(existing));
		when(packRepo.findByCode("COSTELLAZIONE")).thenReturn(Optional.of(existing));
		when(slotRepo.findByPackIdOrderBySlotNumberAsc(1L)).thenReturn(existing.getSlots());
		when(oddsRepo.findByPackId(1L)).thenReturn(existing.getStarOdds());

		service.update(1L, update("COSTELLAZIONE", SLOTS, ODDS));

		// Stessi numeri di slot e stesse rarità: senza il flush in mezzo i vincoli unici fallirebbero
		InOrder order = inOrder(slotRepo, oddsRepo);
		order.verify(slotRepo).deleteAll(any());
		order.verify(oddsRepo).deleteAll(any());
		order.verify(slotRepo).flush();
		order.verify(slotRepo, atLeastOnce()).save(any());
	}

	@Test
	void deleteRemovesSlotsAndOddsBeforeThePack() {
		PackDefinition existing = pack(4L, "TEST_PACK", List.of(PackSlotType.COMMON), List.of());
		when(packRepo.findById(4L)).thenReturn(Optional.of(existing));
		when(openingRepo.existsByPackId(4L)).thenReturn(false);

		service.delete(4L);

		InOrder order = inOrder(slotRepo, oddsRepo, packRepo);
		order.verify(slotRepo).deleteAll(any());
		order.verify(oddsRepo).deleteAll(any());
		order.verify(slotRepo).flush();
		order.verify(packRepo).delete(existing);
	}

	@Test
	void deleteWithOpeningHistoryIsAConflict() {
		when(packRepo.findById(1L)).thenReturn(Optional.of(pack(1L, "ZENIT", List.of(PackSlotType.COMMON), List.of())));
		when(openingRepo.existsByPackId(1L)).thenReturn(true);

		assertEquals(ApiErrorCode.CONFLICT, codeOf(() -> service.delete(1L)));
		verify(packRepo, never()).delete(any());
	}

	@Test
	void restoreRequiresDrawableRarities() {
		PackDefinition retired = pack(1L, "LUNA_PIENA", List.of(PackSlotType.ASCENDANT), List.of());
		retired.setActive(false);
		when(packRepo.findById(1L)).thenReturn(Optional.of(retired));
		when(cardRepo.findByActiveTrue()).thenReturn(oneCardPerRarity().stream()
				.filter(card -> CardRarity.of(card) != CardRarity.ASCENDANT)
				.toList());

		assertEquals(ApiErrorCode.INVALID_PACK_CONFIGURATION, codeOf(() -> service.restore(1L)));
		assertEquals(false, retired.isActive());
	}

	@Test
	void requestValidationRejectsMoreThanFourDecimalsAndMissingFields() {
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

		Set<ConstraintViolation<BackofficePackStarOddsDto>> decimals = validator.validate(
				new BackofficePackStarOddsDto(CardRarity.RARE, new BigDecimal("0.99999")));
		assertEquals(1, decimals.size());

		Set<ConstraintViolation<BackofficePackCreateDto>> missing = validator.validate(new BackofficePackCreateDto(
				"T", "T", null, null, PackPurchaseLimit.NONE, null, null, null, SLOTS, ODDS));
		assertTrue(missing.stream().map(v -> v.getPropertyPath().toString()).toList()
				.containsAll(List.of("price", "active", "sortOrder")));
	}
}
