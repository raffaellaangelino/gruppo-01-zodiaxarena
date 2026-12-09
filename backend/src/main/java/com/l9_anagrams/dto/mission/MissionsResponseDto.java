package com.l9_anagrams.dto.mission;

import com.l9_anagrams.dto.home.ProgressDto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Tavola delle missioni (contratto §12). Le ricompense si accreditano da sole: niente "Riscuoti". */
@Schema(description = "Missions board. Rewards are credited automatically: there is no claim action")
public record MissionsResponseDto(
		MissionPeriodDto daily,
		MissionPeriodDto weekly,
		@Schema(description = "Special weekly mission. Null if none is active", nullable = true) SpecialMissionDto special,
		@Schema(description = "Monthly event") MissionPeriodDto monthly,
		@Schema(description = "Rewarded challenges today, out of the daily limit") ProgressDto rewardedChallenges) {
}
