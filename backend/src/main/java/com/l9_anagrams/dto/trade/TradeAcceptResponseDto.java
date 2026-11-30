package com.l9_anagrams.dto.trade;

import java.util.List;

/**
 * Esito dell'accettazione (§9.5), dal punto di vista di chi accetta.
 * Il contratto prevede elenchi di cardId: qui {cardId, quantity}, come nel resto delle API.
 */
public record TradeAcceptResponseDto(List<TradeCardDto> received, List<TradeCardDto> given) {
}
