package com.l9_anagrams.dto.faction;

import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.God;

import io.swagger.v3.oas.annotations.media.Schema;

/** {@code Faction} del contratto (§1.3): il Dio e il suo elemento. */
@Schema(description = "A faction: the god and the element it boosts")
public record FactionDto(
		@Schema(example = "EFESTO") God god,
		@Schema(example = "FIRE") SignType element) {

	public static FactionDto of(God god) {
		return god == null ? null : new FactionDto(god, god.element());
	}
}
