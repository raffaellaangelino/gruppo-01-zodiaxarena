package com.l9_anagrams.dto.trade;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Una carta del catalogo ({@code cardId} è l'id della {@code CardDefinition}) con la quantità. */
public record TradeCardDto(
		@NotNull Long cardId,
		@Min(1) int quantity) {
}
