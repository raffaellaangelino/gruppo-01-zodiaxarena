package com.l9_anagrams.dto.mission;

import com.l9_anagrams.enums.MissionPeriod;

/**
 * Evento SSE {@code MISSION_COMPLETED}, inviato al giocatore dopo il commit.
 *
 * @param ascendantCardId {@code CardDefinition} dell'Ascendente della stagione ricevuto; {@code null} se non ricevuto
 */
public record MissionCompletedEventDto(
		Long missionId,
		String title,
		MissionPeriod period,
		int reward,
		Long ascendantCardId) {
}
