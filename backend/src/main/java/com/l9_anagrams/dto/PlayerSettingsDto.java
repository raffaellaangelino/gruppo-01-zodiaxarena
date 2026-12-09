package com.l9_anagrams.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Impostazioni del giocatore (contratto §14). Il PUT sostituisce tutte le impostazioni. */
@Schema(description = "Player settings")
public record PlayerSettingsDto(
		@Schema(description = "Show the notes of the Rotolo (match replay). Default true", example = "true")
		@NotNull Boolean replayNotes) {
}
