package com.l9_anagrams.dto.mission;

import java.time.LocalDate;

import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Nuova missione (backoffice).
 *
 * <p>
 * I parametri dipendono dal tipo: {@code maxRounds} solo per {@code WIN_WITHIN_ROUNDS}, {@code minPv} solo per
 * {@code WIN_WITH_MARGIN}, {@code element} solo per {@code WIN_WITH_ELEMENT}. La coerenza la controlla il service.
 */
@Schema(description = "New mission. Parameters depend on type: maxRounds for WIN_WITHIN_ROUNDS, minPv for WIN_WITH_MARGIN, element for WIN_WITH_ELEMENT; other types take none")
public record MissionCreateRequestDto(
		@Schema(example = "W_WIN_FIRE_3") @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Z0-9_]+", message = "must contain only A-Z, 0-9 and _") String code,
		@Schema(example = "Vinci 3 sfide con una carta di Fuoco") @NotBlank @Size(max = 255) String title,
		@NotNull MissionPeriod period,
		@NotNull MissionType type,
		@Schema(nullable = true) Integer maxRounds,
		@Schema(nullable = true) Integer minPv,
		@Schema(nullable = true) SignType element,
		@Schema(example = "3") @Min(1) int target,
		@Schema(example = "10") @Min(0) int reward,
		@Schema(description = "Default true", nullable = true) Boolean active,
		@Schema(nullable = true) LocalDate validFrom,
		@Schema(description = "Last valid day (inclusive)", nullable = true) LocalDate validTo,
		@Schema(description = "Display order within the period. Default 0", nullable = true) Integer sortOrder) {
}
