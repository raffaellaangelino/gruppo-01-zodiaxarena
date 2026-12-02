package com.l9_anagrams.dto.mission;

import com.l9_anagrams.enums.MissionPeriod;

/**
 * Evento SSE MISSION_COMPLETED, inviato al giocatore dopo il commit.
 *
 * @param ascendantCardId CardDefinition dell'Ascendente della stagione ricevuto; null se non ricevuto
 */
public record MissionCompletedEventDto(
		Long missionId,
		String title,
		MissionPeriod period,
		int reward,
		Long ascendantCardId) {
}
