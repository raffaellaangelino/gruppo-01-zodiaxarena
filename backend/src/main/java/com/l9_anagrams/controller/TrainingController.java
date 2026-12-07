package com.l9_anagrams.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.TrainingMatchResponseDto;
import com.l9_anagrams.dto.TrainingRequestDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.TrainingService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/training")
@Tag(name = "Training", description = "Practice match against Ermes, with no rewards")
@SecurityRequirement(name = "bearerAuth")
public class TrainingController {
	private final TrainingService trainingService;

	public TrainingController(TrainingService trainingService) {
		this.trainingService = trainingService;
	}

	@PostMapping
	@Operation(summary = "Play a training match", description = "Plays the authenticated player's deck against Ermes "
			+ "(fixed deck, Faction ERA) on the engine. Gives no credits, does not advance missions and does not "
			+ "count in stats or history. The deck must belong to the player and be valid; a Faction must be chosen.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Training match played", content = @Content(schema = @Schema(implementation = TrainingMatchResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed (deckId missing)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Deck not found or not owned, or player profile not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "422", description = "DECK_INVALID: the deck is invalid or no Faction is chosen", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "500", description = "Ermes' fixed deck is missing from the catalog", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "502", description = "Engine returned an invalid response", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "503", description = "Game engine unavailable", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<TrainingMatchResponseDto> play(
			@Valid @RequestBody TrainingRequestDto request,
			@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(trainingService.play(user.userId(), request.deckId()));
	}
}
