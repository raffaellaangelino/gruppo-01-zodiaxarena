package com.l9_anagrams.dto.profile;

/** Partite READY giocate e loro esiti (§10.3). played = wins + losses + draws. */
public record PlayerStatsDto(long played, long wins, long losses, long draws) {

	public static final PlayerStatsDto EMPTY = new PlayerStatsDto(0, 0, 0, 0);

	public PlayerStatsDto plus(long wins, long losses, long draws) {
		return new PlayerStatsDto(played + wins + losses + draws, this.wins + wins, this.losses + losses,
				this.draws + draws);
	}
}
