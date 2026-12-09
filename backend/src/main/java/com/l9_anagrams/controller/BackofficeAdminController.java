package com.l9_anagrams.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.dto.AdminUserCreateRequestDto;
import com.l9_anagrams.auth.dto.AdminUserCreatedDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.BackofficeAuditLogger;
import com.l9_anagrams.service.BackofficeAuditLogger.Action;
import com.l9_anagrams.service.BackofficeAuditLogger.Entity;
import com.l9_anagrams.service.RegistrationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/backoffice")
@Tag(name = "Backoffice", description = "Administrative account and game-data management")
@SecurityRequirement(name = "bearerAuth")
public class BackofficeAdminController {

    private final RegistrationService registrationService;
    private final BackofficeAuditLogger audit;

    public BackofficeAdminController(RegistrationService registrationService, BackofficeAuditLogger audit) {
        this.registrationService = registrationService;
        this.audit = audit;
    }

    @PostMapping("/admin-users")
    @Operation(summary = "Create an admin user", description = "Create an AppUser with ADMIN role and the associated complete Player welcome account.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Admin account and player created", content = @Content(schema = @Schema(implementation = AdminUserCreatedDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid registration data or birth date", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Not found: returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Email or nickname already taken", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AdminUserCreatedDto> createAdmin(
            @Valid @RequestBody AdminUserCreateRequestDto request) {
        RegistrationService.RegistrationResult result = registrationService.registerAdmin(request);
        audit.record(Action.CREATE, Entity.ADMIN_USER, result.player().appUserId(),
                "nickName=" + result.player().nickName());

        AdminUserCreatedDto response = new AdminUserCreatedDto(
                result.player().id(),
                result.player().appUserId(),
                result.email(),
                result.player().nickName(),
                result.player(),
                result.proposedFaction());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
