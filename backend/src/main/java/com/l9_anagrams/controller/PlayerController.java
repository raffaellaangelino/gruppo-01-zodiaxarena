package com.l9_anagrams.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.FactionChoiceRequestDto;
import com.l9_anagrams.dto.NicknameChangeRequestDto;
import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.dto.PlayerSearchResponseDto;
import com.l9_anagrams.dto.PlayerSettingsDto;
import com.l9_anagrams.dto.faction.PlayerFactionResponseDto;
import com.l9_anagrams.service.FactionService;
import com.l9_anagrams.service.PlayerSearchService;
import com.l9_anagrams.service.PlayerService;
import com.l9_anagrams.exception.ApiErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("api/players")
@Tag(name = "Players", description = "Player profile, faction and settings")
@SecurityRequirement(name = "bearerAuth")
public class PlayerController {
    private final PlayerService playerService;
    private final PlayerSearchService playerSearchService;
    private final FactionService factionService;

    public PlayerController(PlayerService playerService, PlayerSearchService playerSearchService,
            FactionService factionService) {
        this.playerService = playerService;
        this.playerSearchService = playerSearchService;
        this.factionService = factionService;
    }

    @GetMapping("")
    @Operation(hidden = true)
    public ResponseEntity<List<PlayerResponseDto>> getAllPlayers() {
        // TODO utenti devono poter chiamare solo i propri dati
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @GetMapping("/me")
    @Operation(summary = "Get my player profile", description = "Return the authenticated player's profile and onboarding state.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Player profile", content = @Content(schema = @Schema(implementation = PlayerResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Player profile not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerResponseDto> getMe(@AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(playerService.getMe(user.email()));
    }

    @GetMapping("/me/faction")
    @Operation(summary = "Get my faction", description = """
            Current faction, the full-moon change window (72 hours from the full moon; the current one if open,             otherwise the next one; closesAt excluded), whether the faction was already changed in this lunar cycle             and, for each deck, how many creatures each god would boost.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Faction, window and deck impact", content = @Content(schema = @Schema(implementation = PlayerFactionResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerFactionResponseDto> getFaction(@AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(factionService.getFaction(user.userId()));
    }

    @PutMapping("/me/faction")
    @Operation(summary = "Choose or change faction", description = """
            The first choice (onboarding) is always allowed and does not count as a change. After that, one change             per lunar cycle (full moon to full moon), only within 72 hours from the full moon. Choosing the current             god changes nothing. Challenges already created keep the faction they were created with.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Faction set", content = @Content(schema = @Schema(implementation = PlayerResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid faction value", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "FACTION_WINDOW_CLOSED: outside the full-moon window; FACTION_ALREADY_CHANGED: already changed in this lunar cycle", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerResponseDto> chooseFaction(
            @AuthenticationPrincipal AppUserPrincipal user,
            @Valid @RequestBody FactionChoiceRequestDto request) {
        return ResponseEntity.ok(factionService.chooseFaction(user.userId(), request.god()));
    }

    @GetMapping("/me/settings")
    @Operation(summary = "Get my settings", description = "Player preferences. replayNotes: show the notes of the Rotolo (default true).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Settings", content = @Content(schema = @Schema(implementation = PlayerSettingsDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerSettingsDto> getSettings(@AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(playerService.getSettings(user.userId()));
    }

    @PutMapping("/me/settings")
    @Operation(summary = "Update my settings", description = "Replaces all settings: every field is required.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Settings saved", content = @Content(schema = @Schema(implementation = PlayerSettingsDto.class))),
            @ApiResponse(responseCode = "400", description = "Missing or invalid field", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerSettingsDto> updateSettings(
            @AuthenticationPrincipal AppUserPrincipal user,
            @Valid @RequestBody PlayerSettingsDto request) {
        return ResponseEntity.ok(playerService.updateSettings(user.userId(), request));
    }

    @PutMapping("/me/nickname")
    @Operation(summary = "Change nickname", description = "Same rules as registration: 3-16 letters, numbers or underscores, unique ignoring case. No limit on the number of changes; changing only the case of one's own nickname is allowed.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nickname changed", content = @Content(schema = @Schema(implementation = PlayerResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid nickname format", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "NICKNAME_TAKEN: nickname already used by another player", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerResponseDto> changeNickname(
            @AuthenticationPrincipal AppUserPrincipal user,
            @Valid @RequestBody NicknameChangeRequestDto request) {
        return ResponseEntity.ok(playerService.changeNickname(user.userId(), request.nickName()));
    }

    // Percorso letterale: ha la precedenza su /{id}
    @GetMapping("/search")
    @Operation(summary = "Search players", description = "Players whose nickname contains q (case-insensitive, from the 3rd character, max 20), excluding the caller. pendingChallengeId is set when a challenge between the two is already pending.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching players", content = @Content(schema = @Schema(implementation = PlayerSearchResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerSearchResponseDto> search(
            @AuthenticationPrincipal AppUserPrincipal user,
            @RequestParam(name = "q", required = false) String q) {
        return ResponseEntity.ok(playerSearchService.search(user.email(), q));
    }

    @GetMapping("/{id}")
    @Operation(hidden = true)
    public ResponseEntity<PlayerResponseDto> getPlayerById(@PathVariable Long id) {
        // TODO solo admin
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
