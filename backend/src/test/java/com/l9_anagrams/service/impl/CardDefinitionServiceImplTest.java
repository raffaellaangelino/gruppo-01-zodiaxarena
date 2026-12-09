package com.l9_anagrams.service.impl;

import static com.l9_anagrams.service.impl.BackofficeTestData.ARIETE;
import static com.l9_anagrams.service.impl.BackofficeTestData.BILANCIA;
import static com.l9_anagrams.service.impl.BackofficeTestData.SOLE;
import static com.l9_anagrams.service.impl.BackofficeTestData.VENERE;
import static com.l9_anagrams.service.impl.BackofficeTestData.ascendant;
import static com.l9_anagrams.service.impl.BackofficeTestData.creature;
import static com.l9_anagrams.service.impl.BackofficeTestData.pack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.dto.deck.DeckResponse.EffectiveStats;
import com.l9_anagrams.dto.deck.DeckResponse.StatContribution;
import com.l9_anagrams.dto.deck.DeckResponse.StatSource;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.service.PlayerCardService;

/** Dettaglio della carta (§4.3): valori stampati, elemento, copie e pacchetti dai dati reali. */
class CardDefinitionServiceImplTest {
	private static final long APP_USER_ID = 5L;

	private final CardDefinitionRepo cardRepo = mock(CardDefinitionRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final PlayerCardService playerCardService = mock(PlayerCardService.class);
	private final PackDefinitionRepo packRepo = mock(PackDefinitionRepo.class);

	private final CardDefinitionServiceImpl service =
			new CardDefinitionServiceImpl(cardRepo, playerRepo, playerCardService, packRepo);

	private final Player player = new Player();
	private final CardDefinition sunAries = creature(1L, SOLE, ARIETE);
	private final CardDefinition venusLibra = creature(2L, VENERE, BILANCIA);
	private final CardDefinition ascendantAries = ascendant(3L, ARIETE);

	@BeforeEach
	void setUp() {
		player.setId(1L);
		when(playerRepo.findByAppUserId(APP_USER_ID)).thenReturn(Optional.of(player));
		for (CardDefinition card : List.of(sunAries, venusLibra, ascendantAries)) {
			when(cardRepo.findById(card.getId())).thenReturn(Optional.of(card));
		}
		// A: Comuni + Stella (Rara o Leggendaria, 0.5 ciascuna); B: solo Comuni; C: Stella con 4 rarità (0.25)
		when(packRepo.findByActiveTrueOrderBySortOrderAsc()).thenReturn(List.of(
				pack(1L, "A", List.of(PackSlotType.COMMON, PackSlotType.STAR),
						List.of(CardRarity.RARE, CardRarity.LEGENDARY)),
				pack(2L, "B", List.of(PackSlotType.COMMON), List.of()),
				pack(3L, "C", List.of(PackSlotType.STAR),
						List.of(CardRarity.RARE, CardRarity.EPIC, CardRarity.LEGENDARY, CardRarity.ASCENDANT))));
		when(playerCardService.ownership(1L, sunAries)).thenReturn(new CardDetailDto.Owned(2, true, 1, 60));
	}

	@Test
	void creatureDetailExplainsPrintedValuesAndElement() {
		CardDetailDto detail = service.getDetail(APP_USER_ID, 1L);

		assertEquals("SOLE-ARIETE-I", detail.card().code());
		assertEquals(new EffectiveStats(
				List.of(new StatContribution(StatSource.SIGN_BASE, ARIETE.getAtk()),
						new StatContribution(StatSource.PLANET, SOLE.getAtk())),
				List.of(new StatContribution(StatSource.SIGN_BASE, ARIETE.getDef()),
						new StatContribution(StatSource.PLANET, SOLE.getDef()))),
				detail.statsExplained());
		assertEquals(new CardDetailDto.Element(SignType.EARTH, SignType.WATER, "FIRE_ATK_1"), detail.element());
		assertEquals(new CardDetailDto.Owned(2, true, 1, 60), detail.owned());
	}

	@Test
	void legendaryCardComesFromPacksWhoseStarCanBeLegendary() {
		CardDetailDto.HowToObtain howToObtain = service.getDetail(APP_USER_ID, 1L).howToObtain();

		assertEquals(List.of("A", "C"), howToObtain.packs());
		assertEquals(0.5, howToObtain.starOdds());
	}

	@Test
	void commonCardComesFromFixedSlotsWithoutStarOdds() {
		CardDetailDto.HowToObtain howToObtain = service.getDetail(APP_USER_ID, 2L).howToObtain();

		assertEquals(List.of("A", "B"), howToObtain.packs());
		assertNull(howToObtain.starOdds());
	}

	@Test
	void airCardHasARollInsteadOfAFixedBase() {
		CardDetailDto detail = service.getDetail(APP_USER_ID, 2L);

		assertEquals(new StatContribution(StatSource.AIR_ROLL, null), detail.statsExplained().atk().get(0));
		assertEquals(new CardDetailDto.Element(SignType.WATER, SignType.EARTH, "AIR_RANDOM_STATS"),
				detail.element());
	}

	@Test
	void ascendantHasNoStatsAndNoHouse() {
		CardDetailDto detail = service.getDetail(APP_USER_ID, 3L);

		assertNull(detail.statsExplained());
		assertNull(detail.card().house());
		assertNull(detail.card().planet());
		assertEquals("ASCENDENTE-ARIETE", detail.card().code());
		assertEquals(List.of("C"), detail.howToObtain().packs());
	}

	@Test
	void retiredCardHasNoPacks() {
		sunAries.setActive(false);

		CardDetailDto.HowToObtain howToObtain = service.getDetail(APP_USER_ID, 1L).howToObtain();

		assertEquals(List.of(), howToObtain.packs());
		assertNull(howToObtain.starOdds());
	}

	@Test
	void unknownCardIsNotFound() {
		assertThrows(ResourceNotFoundException.class, () -> service.getDetail(APP_USER_ID, 999L));
	}
}
