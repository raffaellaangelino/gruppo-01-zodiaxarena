package com.l9_anagrams.dto.mission.natal;

import java.time.Instant;
import java.util.List;

import com.l9_anagrams.dto.home.ProgressDto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Stato del mazzo natale (o anteprima, con configured false).
 *
 * @param configured  true se il giocatore ha già impostato il mazzo natale
 * @param reward      crediti del completamento
 * @param completed   true se completato e premiato
 * @param completedAt quando è stato premiato; null altrimenti
 * @param timeKnown   true se è stata indicata l'ora di nascita; null se non impostato
 * @param progress    carte possedute sulle 8; null se non impostato e non in anteprima
 * @param cards       le 8 carte obiettivo (Sole, Luna, Mercurio, Venere, Marte, Giove, Saturno, Ascendente);
 *                    vuota se non impostato
 */
@Schema(description = "Natal deck mission: the 8 target cards and the one-time reward")
public record NatalDeckResponseDto(
		@Schema(example = "true") boolean configured,
		@Schema(example = "200") int reward,
		@Schema(example = "false") boolean completed,
		@Schema(nullable = true) Instant completedAt,
		@Schema(example = "true", nullable = true) Boolean timeKnown,
		@Schema(nullable = true) ProgressDto progress,
		List<NatalDeckCardDto> cards) {
}
