package com.l9_anagrams.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.FriendListDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.FriendshipService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/friends")
@Tag(name = "Friends", description = "Accepted friendships and friendship removal")
@SecurityRequirement(name = "bearerAuth")
public class FriendController {

    private final FriendshipService friendshipService;

    public FriendController(FriendshipService friendshipService) {
        this.friendshipService = friendshipService;
    }

    @GetMapping("/me")
    @Operation(summary = "List accepted friends", description = "Return the accepted friends of the authenticated player.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Friend list", content = @Content(schema = @Schema(implementation = FriendListDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Player profile not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<FriendListDto> listFriends(
            @AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(friendshipService.listFriends(user.userId()));
    }

    @DeleteMapping("/{playerId}")
    @Operation(summary = "Remove a friend", description = "Remove an accepted friendship with the specified player.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Friendship removed"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Player or friendship not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Invalid friendship removal", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> removeFriend(
            @PathVariable Long playerId,
            @AuthenticationPrincipal AppUserPrincipal user) {
        friendshipService.removeFriend(user.userId(), playerId);
        return ResponseEntity.noContent().build();
    }
}
