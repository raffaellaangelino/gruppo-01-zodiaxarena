package com.l9_anagrams.controller;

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
import com.l9_anagrams.dto.profile.MyProfileDto;
import com.l9_anagrams.dto.profile.PublicProfileDto;
import com.l9_anagrams.dto.profile.RecentOpponentsDto;
import com.l9_anagrams.dto.profile.ShowcaseDto;
import com.l9_anagrams.service.ExpirationService;
import com.l9_anagrams.service.FactionService;
import com.l9_anagrams.service.PlayerProfileService;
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
    private final PlayerProfileService playerProfileService;
    private final ExpirationService expirationService;

    public PlayerController(PlayerService playerService, PlayerSearchService playerSearchService,
            FactionService factionService, PlayerProfileService playerProfileService,
            ExpirationService expirationService) {
        this.playerService = playerService;
        this.playerSearchService = playerSearchService;
        this.factionService = factionService;
        this.playerProfileService = playerProfileService;
        this.expirationService = expirationService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get my player profile", description = "Return the authenticated player's profile and onboarding state.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Player profile", content = @Content(schema = @Schema(implementation = PlayerResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Player profile not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PlayerResponseDto> getMe(@AuthenticationPrincipal AppUserPrincipal user) {
        // pending.challenges e pending.trades senza sfide e scambi già scaduti (B3)
        expirationService.expireDueFor(user.userId());
        return ResponseEntity.ok(playerService.getMe(user.userId()));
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

    @GetMapping("/recent-opponents")
    @Operation(summary = "Recent opponents", description = """
            Opponents of my played (READY) matches, by most recent match first, each once, without me (max 10).             Same shape as search in the contract (§10.1): player is a PlayerRef (faced is always true, faction is             the opponent's current faction), pendingChallengeId is set when a challenge between the two is pending,             isMe is always false.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recent opponents", content = @Content(schema = @Schema(implementation = RecentOpponentsDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<RecentOpponentsDto> recentOpponents(@AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(playerProfileService.recentOpponents(user.userId()));
    }

    @GetMapping("/me/profile")
    @Operation(summary = "Get my profile", description = """
            Nickname, sun sign code, faction, registration date, statistics of my played (READY) matches,             showcase (catalog card ids, only cards still owned) and collection progress.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "My profile", content = @Content(schema = @Schema(implementation = MyProfileDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<MyProfileDto> getMyProfile(@AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(playerProfileService.myProfile(user.userId()));
    }

    @PutMapping("/me/showcase")
    @Operation(summary = "Set my showcase", description = """
            Replaces the showcase: at most 6 catalog card ids (creatures or Ascendants) that I own, without repeats,             in display order. An empty list clears it.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Showcase saved", content = @Content(schema = @Schema(implementation = ShowcaseDto.class))),
            @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing cardIds, more than 6, null or repeated ids", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "CARD_NOT_OWNED: cards not owned (ids in fieldErrors.rules)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ShowcaseDto> updateShowcase(
            @AuthenticationPrincipal AppUserPrincipal user,
            @Valid @RequestBody ShowcaseDto request) {
        return ResponseEntity.ok(playerProfileService.updateShowcase(user.userId(), request));
    }

    // Variabile: i percorsi letterali (me, search, recent-opponents) hanno la precedenza; search e me sono nickname riservati
    @GetMapping("/{nickname}")
    @Operation(summary = "Get a public profile", description = """
            Public data only (no balance, email, appUserId or collection). Nickname lookup ignores case.             faction is set only if I have already faced the player (or on my own profile). headToHead is from my             side; headToHead and pendingChallengeId are null on my own profile.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Public profile", content = @Content(schema = @Schema(implementation = PublicProfileDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No player with this nickname", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<PublicProfileDto> getPublicProfile(
            @AuthenticationPrincipal AppUserPrincipal user,
            @PathVariable("nickname") String nickname) {
        return ResponseEntity.ok(playerProfileService.publicProfile(user.userId(), nickname));
    }
}
