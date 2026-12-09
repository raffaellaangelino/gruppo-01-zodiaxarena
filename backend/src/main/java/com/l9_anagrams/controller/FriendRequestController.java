package com.l9_anagrams.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.FriendRequestCreateDto;
import com.l9_anagrams.dto.FriendRequestCreatedDto;
import com.l9_anagrams.dto.FriendRequestListDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.FriendshipService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/friend-requests")
@Tag(name = "Friend requests", description = "Send, accept, decline, withdraw, and list friendship requests")
@SecurityRequirement(name = "bearerAuth")
public class FriendRequestController {

    private final FriendshipService friendshipService;

    public FriendRequestController(FriendshipService friendshipService) {
        this.friendshipService = friendshipService;
    }

    @PostMapping
    @Operation(summary = "Create a friend request", description = "Create a pending friendship request for the specified player.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Friend request created", content = @Content(schema = @Schema(implementation = FriendRequestCreatedDto.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Addressee or requester player not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Self-request or existing friendship/request", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<FriendRequestCreatedDto> create(
            @Valid @RequestBody FriendRequestCreateDto request,
            @AuthenticationPrincipal AppUserPrincipal user) {
        FriendRequestCreatedDto response = friendshipService.create(
                user.userId(), request.addresseeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Accept a friend request", description = "Accept a pending friend request addressed to the authenticated player.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Friend request accepted"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Friend request not found for the authenticated player", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Friend request is no longer pending", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> accept(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal user) {
        friendshipService.accept(user.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/decline")
    @Operation(summary = "Decline a friend request", description = "Decline and delete a pending friend request addressed to the authenticated player.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Friend request declined"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Friend request not found for the authenticated player", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Friend request is no longer pending", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> decline(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal user) {
        friendshipService.decline(user.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "Withdraw a friend request", description = "Withdraw and delete a pending friend request sent by the authenticated player.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Friend request withdrawn"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Friend request not found for the authenticated player", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Friend request is no longer pending", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> withdraw(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal user) {
        friendshipService.withdraw(user.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "List friend requests", description = "List pending sent or received friend requests for the authenticated player.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Friend request list", content = @Content(schema = @Schema(implementation = FriendRequestListDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request box", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Player profile not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<FriendRequestListDto> listRequests(
            @Parameter(description = "Friend request box", schema = @Schema(allowableValues = { "SENT", "RECEIVED" }))
            @RequestParam("box") String box,
            @AuthenticationPrincipal AppUserPrincipal user) {
        return ResponseEntity.ok(friendshipService.listRequests(user.userId(), box));
    }
}
