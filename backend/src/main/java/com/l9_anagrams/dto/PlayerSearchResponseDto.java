package com.l9_anagrams.dto;

import java.util.List;

/** Risultato di {@code GET /api/players/search}. */
public record PlayerSearchResponseDto(List<Item> items) {
	/** @param pendingChallengeId la sfida già in attesa tra i due, in qualunque verso; {@code null} se non c'è */

	public record Item(Long id, String nickname, Long pendingChallengeId) {
	}
}
