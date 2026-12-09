package com.l9_anagrams.dto.trade;

/** Evento SSE {@code TRADE_RECEIVED} o {@code TRADE_STATUS_CHANGED}. */
public record TradeEventDto(Long tradeId, String status) {
}
