package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BackofficeCardCreateDto(
        @NotNull CardType type,
        House house,
        @NotNull Long signId,
        Long planetId,
        @NotBlank String imgId,
        // Numero editoriale stampato sulla carta (es. "005"); il codice stabile lo calcola il server
        @NotBlank @Size(max = 10) String number) {
}
