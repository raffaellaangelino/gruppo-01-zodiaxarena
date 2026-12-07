package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Nuova carta del catalogo. Il codice stabile lo calcola il server.
 *
 * @param house    solo per le creature
 * @param planetId solo per le creature
 * @param number   numero editoriale stampato sulla carta, ad esempio {@code 005}
 */
public record BackofficeCardCreateDto(
        @NotNull CardType type,
        House house,
        @NotNull Long signId,
        Long planetId,
        @NotBlank String imgId,
        @NotBlank @Size(max = 10) String number) {
}
