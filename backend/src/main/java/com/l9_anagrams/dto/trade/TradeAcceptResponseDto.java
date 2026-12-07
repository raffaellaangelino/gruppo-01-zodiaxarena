package com.l9_anagrams.dto.trade;

import java.util.List;

/**
 * Esito dell'accettazione (§9.5), dal punto di vista di chi accetta.
 *
 * <p>
 * Il contratto prevede elenchi di {@code cardId}: qui {@code {cardId, quantity}}, come nel resto delle API.
 */
public record TradeAcceptResponseDto(List<TradeCardDto> received, List<TradeCardDto> given) {
}
