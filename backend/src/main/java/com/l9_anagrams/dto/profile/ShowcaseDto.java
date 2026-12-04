package com.l9_anagrams.dto.profile;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** PUT /api/players/me/showcase (§10.3): fino a 6 carte del catalogo possedute, senza ripetizioni; [] la svuota. */
public record ShowcaseDto(
		@Schema(example = "[9, 25]") @NotNull @Size(max = 6) List<@NotNull Long> cardIds) {
}
