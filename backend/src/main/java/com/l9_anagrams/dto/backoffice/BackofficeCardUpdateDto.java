package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Modifica di una carta. Il codice stabile lo ricalcola il server.
 *
 * @param number numero editoriale; {@code null} o vuoto lascia quello attuale
 */
public record BackofficeCardUpdateDto(
        @NotNull CardType type,
        House house,
        @NotNull Long signId,
        Long planetId,
        @NotBlank String imgId,
        @Size(max = 10) String number) {
}
