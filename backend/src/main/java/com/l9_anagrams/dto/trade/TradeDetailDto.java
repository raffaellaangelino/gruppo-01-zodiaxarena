package com.l9_anagrams.dto.trade;

import java.time.LocalDateTime;
import java.util.List;

import com.l9_anagrams.dto.PlayerReferenceDto;
import com.l9_anagrams.enums.TradeInvalidReason;
import com.l9_anagrams.enums.TradeStatus;

/** Dettaglio di uno scambio (§9.4): i campi di §9.1 più le conseguenze per chi guarda. */
public record TradeDetailDto(
		Long id,
		TradeStatus status,
		String direction,
		PlayerReferenceDto counterpart,
		List<TradeCardDto> give,
		List<TradeCardDto> receive,
		LocalDateTime createdAt,
		LocalDateTime expiresAt,
		TradeInvalidReason invalidReason,
		Consequences consequences) {

	/** Calcolate al momento della lettura. */
	public record Consequences(List<ReceiveConsequence> receive, List<GiveConsequence> give) {
	}

	/** @param newForMe oggi chi guarda non ne possiede nessuna copia */
	public record ReceiveConsequence(Long cardId, boolean newForMe) {
	}

	/** @param lastCopy dopo lo scambio chi guarda non ne avrebbe più nessuna copia */
	public record GiveConsequence(Long cardId, boolean lastCopy) {
	}
}
