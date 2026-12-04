package com.l9_anagrams.dto.profile;

import java.util.List;

import com.l9_anagrams.dto.PlayerRefDto;

/**
 * GET /api/players/recent-opponents (§10.2): la forma di §10.1. Dal più recente, senza ripetizioni.
 * pendingChallengeId non nullo = sfida già in attesa tra i due; isMe è sempre false (chi chiama è escluso).
 */
public record RecentOpponentsDto(List<Item> items) {

	public record Item(PlayerRefDto player, Long pendingChallengeId, boolean isMe) {
	}
}
