package com.l9_anagrams.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.mission.MissionsResponseDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.MissionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/missions")
@Tag(name = "Missions", description = "Daily, weekly, special weekly and monthly missions")
@SecurityRequirement(name = "bearerAuth")
public class MissionController {
	private final MissionService missionService;

	public MissionController(MissionService missionService) {
		this.missionService = missionService;
	}

	@GetMapping
	@Operation(summary = "Get the missions board", description = "All active missions of the current day, week and month with the player's progress, "
			+ "the special weekly mission and the rewarded challenges of today. Periods use the configured zone "
			+ "(day from midnight, week from Monday, month from day 1). Rewards are credited automatically when a mission is completed: there is no claim action.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Missions board", content = @Content(schema = @Schema(implementation = MissionsResponseDto.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<MissionsResponseDto> get(@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(missionService.getMissions(user.userId()));
	}
}
