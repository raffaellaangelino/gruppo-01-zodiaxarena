package com.l9_anagrams.dto.mission.natal;

import java.time.LocalDate;
import java.time.LocalTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

/**
 * Dati per calcolare il mazzo natale. Non si salvano: restano solo le carte obiettivo.
 *
 * @param birthDate data di nascita; deve dare il segno solare registrato
 * @param birthTime ora locale italiana ({@code Europe/Rome}); {@code null} se non si conosce (si usa mezzogiorno)
 * @param ascendant segno dell'Ascendente, dichiarato dal giocatore (es. {@code TORO})
 */
@Schema(description = "Birth data for the natal deck; only the resulting target cards are stored")
public record NatalDeckRequestDto(
		@Schema(example = "2001-05-03", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull @Past LocalDate birthDate,
		@Schema(example = "14:30", description = "Local time in Europe/Rome; omit if unknown (noon is used)", type = "string", format = "time") LocalTime birthTime,
		@Schema(example = "TORO", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank String ascendant) {
}
