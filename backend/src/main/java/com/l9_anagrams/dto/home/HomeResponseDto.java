package com.l9_anagrams.dto.home;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Tutto quello che serve alla Home (contratto §3.2). Le parti senza dati valgono {@code null} e la Home non le mostra. */
@Schema(description = "Everything the Home needs in one call")
public record HomeResponseDto(
		@Schema(description = "Rewarded challenges today, out of the daily limit (5)")
		ProgressDto rewardedChallenges,
		@Schema(description = "\"Ti aspettano\": challenges received, replays to watch, trades received")
		List<WaitingItemDto> waiting,
		@Schema(description = "Deck in use. Null if the player has none", nullable = true)
		HomeDeckDto deck,
		@Schema(description = "Daily missions completed today, out of the active daily missions")
		ProgressDto missions,
		@Schema(description = "Packs. Null if the shop has no packs on sale", nullable = true)
		HomePacksDto packs,
		@Schema(description = "Next full moon and whether the faction change window of the current cycle is open")
		FullMoonDto fullMoon) {
}
