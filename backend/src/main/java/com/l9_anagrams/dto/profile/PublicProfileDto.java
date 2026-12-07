package com.l9_anagrams.dto.profile;

import java.time.Instant;
import java.util.List;

import com.l9_anagrams.dto.faction.FactionDto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Profilo pubblico (§10.4): solo dati pubblici. Niente saldo, email, {@code appUserId} né collezione.
 *
 * @param faction segue la regola del {@code PlayerRef}: valorizzata solo se chi guarda ha già affrontato il giocatore
 */
public record PublicProfileDto(
		@Schema(example = "42") Long id,
		@Schema(example = "Maia") String nickname,
		@Schema(description = "Sun sign code", example = "LEONE") String sign,
		@Schema(nullable = true) FactionDto faction,
		boolean faced,
		@Schema(example = "2026-11-05T18:00:00Z") Instant joinedAt,
		PlayerStatsDto stats,
		@Schema(example = "[9, 25, 101]") List<Long> showcase,
		@Schema(nullable = true, description = "Against the viewer; null on one's own profile") HeadToHeadDto headToHead,
		@Schema(nullable = true, example = "31") Long pendingChallengeId,
		boolean isMe) {
}
