package com.l9_anagrams.dto.trade;

import java.time.LocalDateTime;
import java.util.List;

import com.l9_anagrams.dto.PlayerReferenceDto;
import com.l9_anagrams.enums.TradeInvalidReason;
import com.l9_anagrams.enums.TradeStatus;

/**
 * Uno scambio negli elenchi (§9.1). give e receive sono sempre dal punto di vista di chi guarda;
 * direction: RECEIVED se chi guarda è il recipient, SENT se è il proposer.
 */
public record TradeItemDto(
		Long id,
		TradeStatus status,
		String direction,
		PlayerReferenceDto counterpart,
		List<TradeCardDto> give,
		List<TradeCardDto> receive,
		LocalDateTime createdAt,
		LocalDateTime expiresAt,
		TradeInvalidReason invalidReason) {
}
