package com.l9_anagrams.dto.home;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /api/home (contratto §3.2). Le parti senza fonte nel backend valgono null
 * e la Home non le mostra.
 */
@Schema(description = "Everything the Home needs in one call")
public record HomeResponseDto(
		@Schema(description = "Rewarded challenges today. Null until the backend tracks them", nullable = true)
		ProgressDto rewardedChallenges,
		@Schema(description = "\"Ti aspettano\": challenges received, replays to watch, trades received")
		List<WaitingItemDto> waiting,
		@Schema(description = "Deck in use. Null if the player has none", nullable = true)
		HomeDeckDto deck,
		@Schema(description = "Daily missions. Null until the backend has them", nullable = true)
		ProgressDto missions,
		@Schema(description = "Packs. Null if the shop has no packs on sale", nullable = true)
		HomePacksDto packs,
		@Schema(description = "Full moon. Null until the lunar cycle is defined", nullable = true)
		FullMoonDto fullMoon) {
}
