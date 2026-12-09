package com.l9_anagrams.dto.home;

import io.swagger.v3.oas.annotations.media.Schema;

/** Avanzamento "fatti su totale" (sfide premiate, missioni). */
@Schema(description = "Progress: done out of total")
public record ProgressDto(
		@Schema(example = "2") int done,
		@Schema(example = "5") int total) {
}
