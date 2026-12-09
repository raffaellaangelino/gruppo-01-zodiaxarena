package com.l9_anagrams.dto;

import com.l9_anagrams.dto.faction.FactionDto;
import com.l9_anagrams.entity.Player;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * {@code PlayerRef} del contratto (§1.3): un altro giocatore.
 *
 * @param faction la Fazione attuale; {@code null} se chi guarda non lo ha ancora affrontato (D-014)
 * @param faced   almeno una partita READY tra i due
 */
@Schema(description = "Another player. faction is set only when faced (at least one played match between the two)")
public record PlayerRefDto(
		@Schema(example = "42") Long id,
		@Schema(example = "Maia") String nickname,
		FactionDto faction,
		boolean faced) {

	public static PlayerRefDto of(Player player, boolean faced) {
		return new PlayerRefDto(player.getId(), player.getNickName(),
				faced ? FactionDto.of(player.getGod()) : null, faced);
	}
}
