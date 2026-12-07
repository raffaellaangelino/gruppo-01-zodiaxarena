package com.l9_anagrams.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.notification.NotificationListDto;
import com.l9_anagrams.dto.notification.NotificationReadRequestDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.NotificationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Notifiche salvate (contratto §13.1–13.2). Lo stream SSE avvisa con {@code NOTIFICATION_CREATED} (§13.3). */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Stored notifications: list and mark as read")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {
	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping
	@Operation(summary = "List my notifications", description = "Newest first, cursor pagination. Pass nextCursor as cursor to get the next page.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Notification page", content = @Content(schema = @Schema(implementation = NotificationListDto.class))),
			@ApiResponse(responseCode = "400", description = "Invalid cursor or limit", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<NotificationListDto> list(
			@Parameter(description = "nextCursor of the previous page") @RequestParam(name = "cursor", required = false) String cursor,
			@Parameter(description = "Page size, 1-50 (default 20)") @RequestParam(name = "limit", required = false) Integer limit,
			@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(notificationService.list(user.email(), cursor, limit));
	}

	@PostMapping("/read")
	@Operation(summary = "Mark notifications as read", description = "Body { \"ids\": [301] } or { \"all\": true }, not both. Ids of other players are ignored.")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Marked as read"),
			@ApiResponse(responseCode = "400", description = "Neither or both of ids and all", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<Void> markRead(
			@RequestBody NotificationReadRequestDto request,
			@AuthenticationPrincipal AppUserPrincipal user) {
		notificationService.markRead(user.email(), request);
		return ResponseEntity.noContent().build();
	}
}
