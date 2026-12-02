package com.l9_anagrams.dto.home;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/** Luna piena: prossimo inizio e finestra di cambio Fazione. */
@Schema(description = "Next full moon and whether the faction change window is open")
public record FullMoonDto(
		@Schema(example = "2026-11-28T00:00:00Z") Instant nextAt,
		boolean windowOpen) {
}
