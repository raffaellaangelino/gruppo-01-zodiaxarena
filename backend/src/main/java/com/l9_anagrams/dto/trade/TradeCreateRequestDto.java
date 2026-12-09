package com.l9_anagrams.dto.trade;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Proposta di scambio (§9.3): {@code give} e {@code receive} dal punto di vista di chi propone. */
public record TradeCreateRequestDto(
		@NotNull Long recipientId,
		@NotNull List<@Valid @NotNull TradeCardDto> give,
		@NotNull List<@Valid @NotNull TradeCardDto> receive) {
}
