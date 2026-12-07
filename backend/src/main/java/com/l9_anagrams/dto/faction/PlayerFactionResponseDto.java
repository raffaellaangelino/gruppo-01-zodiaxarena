package com.l9_anagrams.dto.faction;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.l9_anagrams.enums.God;

import io.swagger.v3.oas.annotations.media.Schema;

/** Fazione del giocatore, finestra di cambio e impatto su ogni Cielo (contratto §11.2). */
@Schema(description = "The player's faction, the full-moon change window and the impact of each god on the player's decks")
public record PlayerFactionResponseDto(
		@Schema(description = "Current faction. Null until the first choice", nullable = true)
		FactionDto current,
		FactionWindowDto window,
		@Schema(description = "True if the faction was already changed in the current lunar cycle (full moon to full moon). The first choice does not count")
		boolean changedThisCycle,
		@Schema(description = "One entry per deck (Cielo), ordered by id")
		List<DeckImpactDto> deckImpact) {

	@Schema(description = """
			Faction change window: 72 hours from the full moon instant. If open, the current window; \
			otherwise the next one. opensAt included, closesAt excluded""")
	public record FactionWindowDto(
			boolean open,
			@Schema(example = "2026-12-24T01:28:00Z") Instant opensAt,
			@Schema(example = "2026-12-27T01:28:00Z") Instant closesAt) {
	}

	@Schema(description = "How many creatures of the deck each god would boost (creatures of the god's element; the ascendant is not counted)")
	public record DeckImpactDto(
			@Schema(example = "1") Long deckId,
			@Schema(example = "Cielo di Fuoco") String name,
			@Schema(example = "{\"EFESTO\": 3, \"POSEIDONE\": 2, \"DEMETRA\": 1, \"ERA\": 1}")
			Map<God, Integer> creatures) {
	}
}
