package com.l9_anagrams.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.entity.PackSlot;
import com.l9_anagrams.entity.PackStarOdds;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.PackPurchaseLimit;
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.entity.SignType;

/** Segni, pianeti, carte e pacchetti con id, per i test dei service del backoffice. */
final class BackofficeTestData {
	static final Sign ARIETE = sign(1L, "Ariete", SignType.FIRE);
	static final Sign TORO = sign(2L, "Toro", SignType.EARTH);
	static final Sign BILANCIA = sign(7L, "Bilancia", SignType.AIR);

	static final Planet SOLE = planet(1L, "Sole", PlanetTier.LEGENDARY);
	static final Planet LUNA = planet(2L, "Luna", PlanetTier.EPIC);
	static final Planet MARTE = planet(3L, "Marte", PlanetTier.RARE);
	static final Planet VENERE = planet(7L, "Venere", PlanetTier.COMMON);
	static final Planet SATURNO = planet(5L, "Saturno", PlanetTier.RARE);

	private BackofficeTestData() {
	}

	static Sign sign(Long id, String name, SignType type) {
		Sign sign = new Sign(name, type, 10, 10);
		sign.setId(id);
		return sign;
	}

	static Planet planet(Long id, String name, PlanetTier tier) {
		Planet planet = new Planet(name, tier, 1, 1);
		planet.setId(id);
		return planet;
	}

	static CardDefinition creature(Long id, Planet planet, Sign sign) {
		CardDefinition card = new CardDefinition(sign, planet, "card-" + id + ".png");
		card.setId(id);
		return card;
	}

	static CardDefinition ascendant(Long id, Sign sign) {
		CardDefinition card = new CardDefinition(sign, "asc-" + id + ".png");
		card.setId(id);
		return card;
	}

	/** Una carta attiva per ogni rarità: ogni pacchetto è pescabile. */
	static List<CardDefinition> oneCardPerRarity() {
		return new ArrayList<>(List.of(
				creature(10L, VENERE, TORO),
				creature(11L, MARTE, TORO),
				creature(12L, LUNA, ARIETE),
				creature(13L, SOLE, TORO),
				ascendant(14L, TORO)));
	}

	static PackDefinition pack(Long id, String code, List<PackSlotType> slots, List<CardRarity> starRarities) {
		PackDefinition pack = new PackDefinition();
		pack.setId(id);
		pack.setCode(code);
		pack.setName(code);
		pack.setPrice(100);
		pack.setPurchaseLimit(PackPurchaseLimit.NONE);
		pack.setActive(true);
		List<PackSlot> packSlots = new ArrayList<>();
		for (int i = 0; i < slots.size(); i++) {
			PackSlot slot = new PackSlot();
			slot.setPack(pack);
			slot.setSlotNumber(i + 1);
			slot.setSlotType(slots.get(i));
			packSlots.add(slot);
		}
		pack.setSlots(packSlots);
		List<PackStarOdds> odds = new ArrayList<>();
		for (CardRarity rarity : starRarities) {
			PackStarOdds row = new PackStarOdds();
			row.setPack(pack);
			row.setRarity(rarity);
			row.setProbability(BigDecimal.ONE.divide(BigDecimal.valueOf(starRarities.size()), 4,
					java.math.RoundingMode.HALF_UP));
			odds.add(row);
		}
		pack.setStarOdds(odds);
		return pack;
	}
}
