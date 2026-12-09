package com.l9_anagrams.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.dto.mission.MissionCreateRequestDto;
import com.l9_anagrams.dto.mission.MissionDefinitionDto;
import com.l9_anagrams.dto.mission.MissionUpdateRequestDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.MissionBackofficeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/backoffice/missions")
@Tag(name = "Backoffice", description = "Administrative account and game-data management")
@SecurityRequirement(name = "bearerAuth")
public class BackofficeMissionController {
	private final MissionBackofficeService backofficeService;

	public BackofficeMissionController(MissionBackofficeService backofficeService) {
		this.backofficeService = backofficeService;
	}

	@GetMapping
	@Operation(summary = "List mission definitions", description = "All mission definitions, active or not, by period and display order.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Mission definitions", content = @Content(array = @ArraySchema(schema = @Schema(implementation = MissionDefinitionDto.class)))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Not found: returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<List<MissionDefinitionDto>> list() {
		return ResponseEntity.ok(backofficeService.list());
	}

	@PostMapping
	@Operation(summary = "Create a mission", description = "Create a mission definition. Parameters are validated against the type: "
			+ "maxRounds for WIN_WITHIN_ROUNDS, minPv for WIN_WITH_MARGIN, element for WIN_WITH_ELEMENT; other types take none. target must be greater than 0.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Mission created", content = @Content(schema = @Schema(implementation = MissionDefinitionDto.class))),
			@ApiResponse(responseCode = "400", description = "Invalid fields or parameters for the type", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Not found: returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "Mission code already exists", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<MissionDefinitionDto> create(@Valid @RequestBody MissionCreateRequestDto request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(backofficeService.create(request));
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Update a mission", description = "Change only active, validFrom and validTo. Target, reward and type cannot change: "
			+ "deactivate the mission and create a new one. Missions are never deleted.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Mission updated", content = @Content(schema = @Schema(implementation = MissionDefinitionDto.class))),
			@ApiResponse(responseCode = "400", description = "validTo before validFrom", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Mission not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<MissionDefinitionDto> update(
			@PathVariable("id") Long id,
			@RequestBody MissionUpdateRequestDto request) {
		return ResponseEntity.ok(backofficeService.update(id, request));
	}
}
