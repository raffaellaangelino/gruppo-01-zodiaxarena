package com.l9_anagrams.dto.mission;

import java.time.Instant;

import com.l9_anagrams.dto.home.ProgressDto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Special weekly mission: credits every week, plus the Ascendant of the season the first time it is completed in a zodiac season")
public record SpecialMissionDto(
		@Schema(description = "Mission definition id", example = "11") Long id,
		@Schema(example = "Vinci 3 sfide con una carta dell'elemento della stagione") String title,
		@Schema(description = "Progress in the current week") ProgressDto progress,
		@Schema(example = "30") int reward,
		@Schema(description = "Sign of the current zodiac season, whose Ascendant is the prize", example = "SAGITTARIO") String ascendantOfSeason,
		@Schema(description = "Completed this week") boolean completed,
		@Schema(description = "Ascendant of the season already received in this zodiac season") boolean ascendantClaimed,
		@Schema(description = "When the week ends", example = "2026-11-16T00:00:00Z") Instant renewsAt) {
}
