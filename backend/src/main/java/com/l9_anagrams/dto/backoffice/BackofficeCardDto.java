package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.dto.CardDefinitionResponseDto;
import com.l9_anagrams.entity.CardDefinition;

public record BackofficeCardDto(
        Long id,
        CardDefinitionResponseDto card,
        boolean active) {

    public static BackofficeCardDto from(CardDefinition card) {
        return new BackofficeCardDto(
                card.getId(),
                CardDefinitionResponseDto.from(card),
                card.isActive());
    }
}
