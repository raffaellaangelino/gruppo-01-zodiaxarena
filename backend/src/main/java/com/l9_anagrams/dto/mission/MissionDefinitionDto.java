package com.l9_anagrams.dto.mission;

import java.time.LocalDate;

import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A mission definition (backoffice)")
public record MissionDefinitionDto(
		Long id,
		@Schema(example = "D_PLAY_3") String code,
		@Schema(example = "Gioca 3 sfide") String title,
		MissionPeriod period,
		MissionType type,
		@Schema(description = "WIN_WITHIN_ROUNDS only", nullable = true) Integer maxRounds,
		@Schema(description = "WIN_WITH_MARGIN only", nullable = true) Integer minPv,
		@Schema(description = "WIN_WITH_ELEMENT only", nullable = true) SignType element,
		@Schema(example = "3") int target,
		@Schema(example = "5") int reward,
		boolean active,
		@Schema(description = "Null = no start limit", nullable = true) LocalDate validFrom,
		@Schema(description = "Last valid day (inclusive). Null = no end limit", nullable = true) LocalDate validTo,
		int sortOrder) {

	public static MissionDefinitionDto from(MissionDefinition mission) {
		return new MissionDefinitionDto(mission.getId(), mission.getCode(), mission.getTitle(), mission.getPeriod(),
				mission.getType(), mission.getMaxRounds(), mission.getMinPv(), mission.getElement(),
				mission.getTarget(), mission.getReward(), mission.isActive(), mission.getValidFrom(),
				mission.getValidTo(), mission.getSortOrder());
	}
}
