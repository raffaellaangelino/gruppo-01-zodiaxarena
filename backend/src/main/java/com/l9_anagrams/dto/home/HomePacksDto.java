package com.l9_anagrams.dto.home;

import com.l9_anagrams.dto.shop.SunCounterDto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Pacchetti nella Home: quanti base se ne possono comprare e il contatore del Sole. */
@Schema(description = "Packs summary for the Home")
public record HomePacksDto(
		@Schema(description = "How many base (cheapest) packs the balance can buy", example = "3") long affordable,
		SunCounterDto sunCounter) {
}
