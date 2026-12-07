package com.l9_anagrams.dto.mission.natal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Una carta obiettivo del mazzo natale.
 *
 * @param planet           pianeta (es. {@code MARTE}); {@code null} per l'Ascendente
 * @param sign             segno (es. {@code TORO})
 * @param cardDefinitionId la carta di catalogo che la rappresenta (Casa I); {@code null} se manca dal catalogo
 * @param owned            {@code true} se il giocatore ne possiede una copia, di qualsiasi Casa
 */
@Schema(description = "A natal deck target card: any House counts")
public record NatalDeckCardDto(
		@Schema(example = "MARTE", nullable = true, description = "null for the Ascendant") String planet,
		@Schema(example = "TORO") String sign,
		@Schema(example = "42", nullable = true) Long cardDefinitionId,
		@Schema(example = "true") boolean owned) {
}
