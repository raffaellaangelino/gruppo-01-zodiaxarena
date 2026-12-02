package com.l9_anagrams.dto.mission;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Cosa ha ricevuto chi guarda da questa partita (GET /api/matches/{id}). */
@Schema(description = "What this match gave to the viewer")
public record MatchRewardsDto(
		@Schema(description = "End-of-challenge credits (0 if the challenge was not rewarded for the viewer). Mission credits are not included", example = "5") long credits,
		@Schema(description = "Missions completed by this match") List<CompletedMissionDto> missionsCompleted,
		@Schema(description = "CardDefinition id of the Ascendant of the season received with this match; null if none", nullable = true, example = "85") Long ascendant) {

	@Schema(description = "A mission completed by the match")
	public record CompletedMissionDto(
			@Schema(example = "2") Long id,
			@Schema(example = "Vinci 1 sfida") String title,
			@Schema(example = "5") int reward) {
	}
}
