package com.l9_anagrams.dto.faction;

import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.God;

import io.swagger.v3.oas.annotations.media.Schema;

/** Una voce di GET /api/factions: solo codici e valori, i testi li traduce il frontend. */
@Schema(description = "A god of the current phase, with the bonus it gives to creatures of its element when they enter play")
public record FactionInfoDto(
		@Schema(example = "EFESTO") God god,
		@Schema(example = "FIRE") SignType element,
		@Schema(description = "ATK bonus for each creature of the god's element", example = "2") int atkBonus,
		@Schema(description = "DEF bonus for each creature of the god's element", example = "0") int defBonus) {

	public static FactionInfoDto of(God god) {
		return new FactionInfoDto(god, god.element(), god.atkBonus(), god.defBonus());
	}
}
