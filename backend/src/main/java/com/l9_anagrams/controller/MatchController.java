package com.l9_anagrams.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.MatchResponseDto;
import com.l9_anagrams.dto.match.MatchHistoryDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.MatchService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/matches")
@Tag(name = "Matches", description = "Played matches: replay (Rotolo) and seen state")
@SecurityRequirement(name = "bearerAuth")
public class MatchController {
	private final MatchService matchService;

	public MatchController(MatchService matchService) {
		this.matchService = matchService;
	}

	@GetMapping("")
	@Operation(summary = "List my played matches", description = """
			READY matches of the authenticated player, newest first (completedAt, then id), cursor pagination. 			Filters apply before pagination. result is from the viewer's side and also matches unseen matches. 			When seen is false, result, endReason, finalHp and rounds are null (no spoilers). 			endReason is the engine's: KO, DECKS_EXHAUSTED, ROUND_LIMIT.""")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Matches", content = @Content(schema = @Schema(implementation = MatchHistoryDto.class))),
			@ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: invalid result, cursor or limit", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<MatchHistoryDto> history(
			@AuthenticationPrincipal AppUserPrincipal user,
			@Parameter(description = "WIN, LOSS or DRAW, from the viewer's side") @RequestParam(name = "result", required = false) String result,
			@Parameter(description = "Only matches against this player") @RequestParam(name = "opponentId", required = false) Long opponentId,
			@Parameter(description = "nextCursor of the previous page") @RequestParam(name = "cursor", required = false) String cursor,
			@Parameter(description = "Page size, 1-50 (default 20)") @RequestParam(name = "limit", required = false) Integer limit) {
		return ResponseEntity.ok(matchService.history(user.userId(), result, opponentId, cursor, limit));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a played match", description = "Return the engine result as stored, the two players, the viewer's side (A = challenger, B = challenged) "
			+ "and what the match gave to the viewer (rewards: end-of-challenge credits, missions completed, Ascendant of the season).")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Match", content = @Content(schema = @Schema(implementation = MatchResponseDto.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Match not found, not ready, or not yours", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<MatchResponseDto> get(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(matchService.get(user.userId(), id));
	}

	@PostMapping("/{id}/seen")
	@Operation(summary = "Mark a match as seen", description = "Called when the player opens the replay: removes it from TO_PLAY. "
			+ "The first time it also advances WATCH_REPLAYS missions (a completed mission is credited automatically and sends MISSION_COMPLETED). Idempotent.")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Marked as seen"),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Match not found, not ready, or not yours", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<Void> seen(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		matchService.markSeen(user.userId(), id);
		return ResponseEntity.noContent().build();
	}
}
