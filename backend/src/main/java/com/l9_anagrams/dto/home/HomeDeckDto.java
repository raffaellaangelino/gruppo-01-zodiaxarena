package com.l9_anagrams.dto.home;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Il Cielo in uso: il mazzo modificato più di recente. */
@Schema(description = "The player's deck in use (most recently updated)")
public record HomeDeckDto(
		@Schema(example = "Cielo di Fuoco") String name,
		@Schema(description = "True if the deck can be used in a challenge") boolean valid,
		@Schema(description = "Creature cards in slot order (SOLE ... VENERE)") List<CardThumbDto> cards) {
}
