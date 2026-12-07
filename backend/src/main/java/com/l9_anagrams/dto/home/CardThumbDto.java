package com.l9_anagrams.dto.home;

import com.l9_anagrams.entity.CardDefinition;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Carta ridotta per la Home.
 *
 * <p>
 * L'illustrazione è un asset del frontend: il backend manda {@code imgId}, da cui il frontend ricava
 * l'immagine, e il codice stabile del catalogo (§1.3).
 */
@Schema(description = "Reduced card for the Home deck strip")
public record CardThumbDto(
		@Schema(example = "5") Long id,
		@Schema(description = "Stable catalog code (contract §1.3)", example = "SOLE-LEONE-I") String code,
		@Schema(example = "za-005-sole-leone.png") String imgId) {

	public static CardThumbDto from(CardDefinition card) {
		return new CardThumbDto(card.getId(), card.getCode(), card.getImgId());
	}
}
