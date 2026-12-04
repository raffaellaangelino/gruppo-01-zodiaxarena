package com.l9_anagrams.dto.match;

import java.time.Instant;
import java.util.List;

import com.l9_anagrams.dto.PlayerRefDto;
import com.l9_anagrams.enums.MatchResult;

import io.swagger.v3.oas.annotations.media.Schema;

/** GET /api/matches (§8.1): storico delle partite, dalla più recente, a pagine con cursore. */
public record MatchHistoryDto(List<Item> items, @Schema(description = "Pass as cursor for the next page; null on the last page") String nextCursor) {

	/**
	 * Una partita. Se seen è false, result, endReason, finalHp e rounds sono null (niente spoiler).
	 *
	 * @param endReason come l'engine: KO, DECKS_EXHAUSTED, ROUND_LIMIT
	 */
	public record Item(
			@Schema(example = "88") Long id,
			@Schema(example = "2026-11-10T21:00:00Z") Instant playedAt,
			PlayerRefDto opponent,
			boolean seen,
			@Schema(nullable = true) MatchResult result,
			@Schema(nullable = true, example = "KO") String endReason,
			@Schema(nullable = true) FinalHp finalHp,
			@Schema(nullable = true, example = "9") Integer rounds) {
	}

	/** PV a fine partita, dal punto di vista di chi guarda. */
	public record FinalHp(int me, int opponent) {
	}
}
