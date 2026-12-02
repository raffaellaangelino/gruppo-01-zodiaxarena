package com.l9_anagrams.dto.mission;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Missions of one period (day, week or month): all active missions, possibly more than 3")
public record MissionPeriodDto(
		@Schema(description = "When the period ends and progress starts again from zero", example = "2026-11-12T00:00:00Z") Instant renewsAt,
		List<MissionItemDto> items) {
}
