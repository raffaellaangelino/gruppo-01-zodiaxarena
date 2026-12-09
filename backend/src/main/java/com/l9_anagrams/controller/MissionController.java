package com.l9_anagrams.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.mission.MissionsResponseDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckRequestDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckResponseDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.MissionService;
import com.l9_anagrams.service.NatalDeckService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/missions")
@Tag(name = "Missions", description = "Daily, weekly, special weekly and monthly missions, and the one-time natal deck")
@SecurityRequirement(name = "bearerAuth")
public class MissionController {
	private final MissionService missionService;
	private final NatalDeckService natalDeckService;

	public MissionController(MissionService missionService, NatalDeckService natalDeckService) {
		this.missionService = missionService;
		this.natalDeckService = natalDeckService;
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

	@GetMapping("/natal")
	@Operation(summary = "Get the natal deck mission", description = "The 8 target cards of the player's natal deck "
			+ "(Sun, Moon, Mercury, Venus, Mars, Jupiter, Saturn and Ascendant) with which ones are owned, in any House. "
			+ "When all 8 are owned at the same time the reward is credited once, automatically (SSE NATAL_DECK_COMPLETED). "
			+ "configured is false until the player sets the natal deck up.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Natal deck state", content = @Content(schema = @Schema(implementation = NatalDeckResponseDto.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<NatalDeckResponseDto> getNatal(@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(natalDeckService.get(user.userId()));
	}

	@PostMapping("/natal/preview")
	@Operation(summary = "Preview the natal deck", description = "Computes the 8 target cards from the birth data without saving anything. "
			+ "The Sun is the registered Sun sign; Moon and planets are computed at the birth time in Europe/Rome (noon if birthTime is omitted); "
			+ "the Ascendant is the declared sign.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Target cards (configured is false)", content = @Content(schema = @Schema(implementation = NatalDeckResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Invalid birth data or unknown ascendant sign", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "422", description = "BIRTH_DATE_MISMATCH: the date does not give the registered Sun sign", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<NatalDeckResponseDto> previewNatal(@AuthenticationPrincipal AppUserPrincipal user,
			@Valid @RequestBody NatalDeckRequestDto request) {
		return ResponseEntity.ok(natalDeckService.preview(user.userId(), request));
	}

	@PostMapping("/natal")
	@Operation(summary = "Set up the natal deck", description = "Saves the 8 target cards once; birth date and time are not stored "
			+ "and the targets cannot be changed afterwards. If the player already owns all of them the reward is credited now.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Natal deck set up", content = @Content(schema = @Schema(implementation = NatalDeckResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Invalid birth data or unknown ascendant sign", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "NATAL_CHART_ALREADY_SET", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "422", description = "BIRTH_DATE_MISMATCH: the date does not give the registered Sun sign", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<NatalDeckResponseDto> setupNatal(@AuthenticationPrincipal AppUserPrincipal user,
			@Valid @RequestBody NatalDeckRequestDto request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(natalDeckService.setup(user.userId(), request));
	}
}
