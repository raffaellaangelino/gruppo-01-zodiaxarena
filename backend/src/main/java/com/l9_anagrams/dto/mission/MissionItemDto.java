package com.l9_anagrams.dto.mission;

import com.l9_anagrams.dto.home.ProgressDto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A mission of the current period")
public record MissionItemDto(
		@Schema(description = "Mission definition id", example = "1") Long id,
		@Schema(example = "Gioca 3 sfide") String title,
		@Schema(description = "Progress in the current period (done is capped at total)") ProgressDto progress,
		@Schema(description = "Credits credited automatically on completion", example = "5") int reward,
		@Schema(description = "Completed in the current period") boolean completed) {
}
