package com.l9_anagrams.dto.profile;

import java.time.Instant;
import java.util.List;

import com.l9_anagrams.dto.CollectionProgressDto;
import com.l9_anagrams.dto.faction.FactionDto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Profilo del giocatore autenticato (§10.3). */
public record MyProfileDto(
		@Schema(example = "Lyra") String nickname,
		@Schema(description = "Sun sign code", example = "LEONE") String sign,
		@Schema(nullable = true) FactionDto faction,
		@Schema(example = "2026-11-05T18:00:00Z") Instant joinedAt,
		PlayerStatsDto stats,
		@Schema(description = "Showcase: catalog card ids, in order, only cards still owned", example = "[9, 25, 101]") List<Long> showcase,
		CollectionProgressDto collection) {
}
