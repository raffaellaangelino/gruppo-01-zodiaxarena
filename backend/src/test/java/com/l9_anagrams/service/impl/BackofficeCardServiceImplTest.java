package com.l9_anagrams.service.impl;

import static com.l9_anagrams.service.impl.BackofficeTestData.ARIETE;
import static com.l9_anagrams.service.impl.BackofficeTestData.BILANCIA;
import static com.l9_anagrams.service.impl.BackofficeTestData.LUNA;
import static com.l9_anagrams.service.impl.BackofficeTestData.MARTE;
import static com.l9_anagrams.service.impl.BackofficeTestData.SATURNO;
import static com.l9_anagrams.service.impl.BackofficeTestData.SOLE;
import static com.l9_anagrams.service.impl.BackofficeTestData.TORO;
import static com.l9_anagrams.service.impl.BackofficeTestData.VENERE;
import static com.l9_anagrams.service.impl.BackofficeTestData.ascendant;
import static com.l9_anagrams.service.impl.BackofficeTestData.creature;
import static com.l9_anagrams.service.impl.BackofficeTestData.oneCardPerRarity;
import static com.l9_anagrams.service.impl.BackofficeTestData.pack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.backoffice.BackofficeCardCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardUpdateDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PlanetRepo;
import com.l9_anagrams.repo.SignRepo;
import com.l9_anagrams.service.BackofficeAuditLogger;

class BackofficeCardServiceImplTest {
	private final CardDefinitionRepo cardRepo = mock(CardDefinitionRepo.class);
	private final SignRepo signRepo = mock(SignRepo.class);
	private final PlanetRepo planetRepo = mock(PlanetRepo.class);
	private final PackDefinitionRepo packRepo = mock(PackDefinitionRepo.class);
	private final BackofficeAuditLogger audit = mock(BackofficeAuditLogger.class);

	private final BackofficeCardServiceImpl service =
			new BackofficeCardServiceImpl(cardRepo, signRepo, planetRepo, packRepo, audit);

	@BeforeEach
	void setUp() {
		for (var sign : List.of(ARIETE, TORO, BILANCIA)) {
			when(signRepo.findById(sign.getId())).thenReturn(Optional.of(sign));
		}
		for (var planet : List.of(SOLE, LUNA, MARTE, VENERE, SATURNO)) {
			when(planetRepo.findById(planet.getId())).thenReturn(Optional.of(planet));
		}
		when(cardRepo.findByActiveTrue()).thenReturn(oneCardPerRarity());
		when(cardRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
	}

	private CardDefinition stored(CardDefinition card) {
		when(cardRepo.findById(card.getId())).thenReturn(Optional.of(card));
		return card;
	}

	private static ApiErrorCode codeOf(Runnable action) {
		return assertThrows(ConflictException.class, action::run).getCode();
	}

	@Test
	void createdCardsGetTheStableCodeAndTheEditorialNumber() {
		when(cardRepo.findByPlanetIdAndSignId(LUNA.getId(), TORO.getId())).thenReturn(Optional.empty());
		when(cardRepo.findBySignIdAndPlanetIsNull(BILANCIA.getId())).thenReturn(Optional.empty());

		var creature = service.create(new BackofficeCardCreateDto(CardType.CREATURE, House.I, TORO.getId(),
				LUNA.getId(), "za-014-luna-toro.png", " 014 "));
		var ascendant = service.create(new BackofficeCardCreateDto(CardType.ASCENDANT, null, BILANCIA.getId(),
				null, "za-asc-07-ascendente-bilancia.png", "ASC-07"));

		assertEquals("LUNA-TORO-I", creature.card().code());
		assertEquals("014", creature.card().number());
		assertEquals("ASCENDENTE-BILANCIA", ascendant.card().code());
		assertEquals("ASC-07", ascendant.card().number());
	}

	@Test
	void updateFollowsTheNewIdentityAndKeepsTheNumberWhenNotSent() {
		CardDefinition card = stored(creature(1L, VENERE, ARIETE));
		card.setNumber("073");
		when(cardRepo.findByPlanetIdAndSignId(VENERE.getId(), TORO.getId())).thenReturn(Optional.empty());

		service.update(1L, new BackofficeCardUpdateDto(CardType.CREATURE, House.I, TORO.getId(), VENERE.getId(),
				"x.png", null));

		assertEquals("VENERE-TORO-I", card.getCode());
		assertEquals("073", card.getNumber());

		service.update(1L, new BackofficeCardUpdateDto(CardType.CREATURE, House.I, TORO.getId(), VENERE.getId(),
				"x.png", "074"));
		assertEquals("074", card.getNumber());
	}

	@Test
	void updateToATakenPairIsAConflictAndLeavesTheCardUntouched() {
		CardDefinition card = stored(creature(1L, VENERE, ARIETE));
		when(cardRepo.findByPlanetIdAndSignId(VENERE.getId(), TORO.getId()))
				.thenReturn(Optional.of(creature(2L, VENERE, TORO)));

		assertEquals(ApiErrorCode.CARD_DEFINITION_ALREADY_EXISTS, codeOf(() -> service.update(1L,
				new BackofficeCardUpdateDto(CardType.CREATURE, House.I, TORO.getId(), VENERE.getId(), "x.png", null))));

		// Nessuna modifica prima del controllo: l'auto-flush non può scrivere una carta duplicata
		assertSame(ARIETE, card.getSign());
		assertEquals("card-1.png", card.getImgId());
		verify(cardRepo, never()).save(any());
	}

	@Test
	void updateOfTheSameCardKeepsItsOwnPair() {
		CardDefinition card = stored(creature(1L, VENERE, ARIETE));
		when(cardRepo.findByPlanetIdAndSignId(VENERE.getId(), ARIETE.getId())).thenReturn(Optional.of(card));

		service.update(1L, new BackofficeCardUpdateDto(CardType.CREATURE, House.I, ARIETE.getId(), VENERE.getId(),
				"  nuova.png ", null));

		assertEquals("nuova.png", card.getImgId());
		verify(audit).record(any(), any(), any(), any());
	}

	@Test
	void deactivatingAnOrdinaryCardWorks() {
		CardDefinition card = stored(creature(1L, MARTE, ARIETE));

		service.softDelete(1L);

		assertFalse(card.isActive());
		verify(audit).record(BackofficeAuditLogger.Action.DEACTIVATE, BackofficeAuditLogger.Entity.CARD, 1L,
				"code=MARTE-ARIETE-I number=null type=CREATURE sign=Ariete planet=Marte house=I imgId=card-1.png active=false");
	}

	@Test
	void sunCardsCannotBeDeactivated() {
		CardDefinition sun = stored(creature(1L, SOLE, ARIETE));
		assertEquals(ApiErrorCode.CARD_REQUIRED_BY_GAME, codeOf(() -> service.softDelete(1L)));
		assertTrue(sun.isActive());
	}

	@Test
	void ermesTrainingCardsCannotBeDeactivated() {
		stored(creature(1L, VENERE, BILANCIA));
		stored(ascendant(2L, BILANCIA));
		assertEquals(ApiErrorCode.CARD_REQUIRED_BY_GAME, codeOf(() -> service.softDelete(1L)));
		assertEquals(ApiErrorCode.CARD_REQUIRED_BY_GAME, codeOf(() -> service.softDelete(2L)));
	}

	@Test
	void theLastActiveAscendantCannotBeDeactivated() {
		CardDefinition last = stored(ascendant(14L, TORO));
		when(cardRepo.findByActiveTrue()).thenReturn(oneCardPerRarity());
		assertEquals(ApiErrorCode.CARD_REQUIRED_BY_GAME, codeOf(() -> service.softDelete(last.getId())));
	}

	@Test
	void theLastCardOfARarityUsedByAPackOnSaleCannotBeDeactivated() {
		CardDefinition lastEpic = stored(creature(12L, LUNA, ARIETE));
		when(packRepo.findByActiveTrueOrderBySortOrderAsc()).thenReturn(List.of(
				pack(1L, "ZENIT", List.of(PackSlotType.COMMON, PackSlotType.STAR), List.of(CardRarity.RARE, CardRarity.EPIC))));

		assertEquals(ApiErrorCode.CARD_REQUIRED_BY_GAME, codeOf(() -> service.softDelete(lastEpic.getId())));
	}

	@Test
	void theLastCardOfARarityNoPackUsesCanBeDeactivated() {
		CardDefinition lastEpic = stored(creature(12L, LUNA, ARIETE));
		when(packRepo.findByActiveTrueOrderBySortOrderAsc()).thenReturn(List.of(
				pack(1L, "COSTELLAZIONE", List.of(PackSlotType.COMMON), List.of())));

		service.softDelete(lastEpic.getId());
		assertFalse(lastEpic.isActive());
	}

	@Test
	void changingWhatARequiredCardIsIsBlockedButItsImageCanChange() {
		CardDefinition sun = stored(creature(1L, SOLE, ARIETE));
		when(cardRepo.findByPlanetIdAndSignId(SOLE.getId(), ARIETE.getId())).thenReturn(Optional.of(sun));

		assertEquals(ApiErrorCode.CARD_REQUIRED_BY_GAME, codeOf(() -> service.update(1L,
				new BackofficeCardUpdateDto(CardType.CREATURE, House.I, ARIETE.getId(), SATURNO.getId(), "x.png", null))));

		service.update(1L, new BackofficeCardUpdateDto(CardType.CREATURE, House.I, ARIETE.getId(), SOLE.getId(),
				"sole-ariete-v2.png", null));
		assertEquals("sole-ariete-v2.png", sun.getImgId());
	}

	@Test
	void deactivatingAnInactiveCardIsANoOp() {
		CardDefinition card = stored(creature(1L, SOLE, ARIETE));
		card.setActive(false);

		service.softDelete(1L);
		verify(cardRepo, never()).save(any());
	}

	@Test
	void otherActiveCardsOfTheSameRarityAllowDeactivation() {
		List<CardDefinition> catalog = new ArrayList<>(oneCardPerRarity());
		catalog.add(creature(20L, LUNA, BILANCIA));
		when(cardRepo.findByActiveTrue()).thenReturn(catalog);
		CardDefinition epic = stored(creature(12L, LUNA, ARIETE));

		service.softDelete(epic.getId());
		assertFalse(epic.isActive());
		verify(packRepo, never()).findByActiveTrueOrderBySortOrderAsc();
	}
}
