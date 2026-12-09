package com.l9_anagrams.dto.profile;

import java.util.List;

import com.l9_anagrams.dto.PlayerRefDto;

/** Avversari recenti (§10.2), nella forma di §10.1: dal più recente, senza ripetizioni. */
public record RecentOpponentsDto(List<Item> items) {
	/**
	 * @param pendingChallengeId la sfida già in attesa tra i due; {@code null} se non c'è
	 * @param isMe               sempre {@code false}: chi chiama è escluso
	 */

	public record Item(PlayerRefDto player, Long pendingChallengeId, boolean isMe) {
	}
}
