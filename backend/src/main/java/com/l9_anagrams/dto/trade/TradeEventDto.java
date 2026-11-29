package com.l9_anagrams.dto.trade;

/** Dati degli eventi SSE TRADE_RECEIVED e TRADE_STATUS_CHANGED. */
public record TradeEventDto(Long tradeId, String status) {
}
