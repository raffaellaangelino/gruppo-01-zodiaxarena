package com.l9_anagrams.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Una carta del catalogo (contratto §1.3, §4.1).
 *
 * <p>
 * L'illustrazione è un asset del frontend: il backend manda {@code imgId}, il frontend ricava l'immagine.
 *
 * @param house  assente per gli Ascendenti
 * @param planet assente per gli Ascendenti
 */
public record CardDefinitionResponseDto(
		@Schema(example = "53") Long id,
		@Schema(description = "Stable catalog code, the same in every environment", example = "SOLE-LEONE-I") String code,
		@Schema(description = "Editorial number printed on the card (Ascendants: ASC-NN)", example = "005") String number,
		CardType type,
		@JsonInclude(JsonInclude.Include.NON_NULL) House house, // absent for ASCENDANT
		SignResponseDto sign,
		@JsonInclude(JsonInclude.Include.NON_NULL) PlanetResponseDto planet, // absent for ASCENDANT
		@Schema(description = "Image file name, resolved by the frontend", example = "za-005-sole-leone.png") String imgId) {
	public static CardDefinitionResponseDto from(CardDefinition card) {
		return new CardDefinitionResponseDto(
				card.getId(),
				card.getCode(),
				card.getNumber(),
				card.getType(),
				card.getHouse(),
				SignResponseDto.from(card.getSign()),
				card.getPlanet() == null ? null : PlanetResponseDto.from(card.getPlanet()),
				card.getImgId());
	}
}
