package com.l9_anagrams.dto.trade;

import java.time.LocalDateTime;
import java.util.List;

import com.l9_anagrams.dto.PlayerReferenceDto;
import com.l9_anagrams.enums.TradeInvalidReason;
import com.l9_anagrams.enums.TradeStatus;

/**
 * Uno scambio negli elenchi (§9.1).
 *
 * @param direction {@code RECEIVED} se chi guarda è il destinatario, {@code SENT} se l'ha proposto
 * @param give      dal punto di vista di chi guarda
 * @param receive   dal punto di vista di chi guarda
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
