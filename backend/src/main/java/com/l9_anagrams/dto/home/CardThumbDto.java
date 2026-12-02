package com.l9_anagrams.dto.home;

import com.l9_anagrams.entity.CardDefinition;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Carta ridotta per la Home. L'illustrazione è un asset del frontend: il backend manda imgId
 * e il codice (imgId senza estensione), da cui il frontend ricava l'immagine.
 */
@Schema(description = "Reduced card for the Home deck strip")
public record CardThumbDto(
		@Schema(example = "5") Long id,
		@Schema(description = "Stable catalog code: imgId without extension", example = "za-005-sole-leone") String code,
		@Schema(example = "za-005-sole-leone.png") String imgId) {

	public static CardThumbDto from(CardDefinition card) {
		String imgId = card.getImgId();
		String code = imgId == null ? null : imgId.replaceFirst("(?i)\\.[a-z]+$", "");
		return new CardThumbDto(card.getId(), code, imgId);
	}
}
