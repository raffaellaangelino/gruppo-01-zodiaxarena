package com.l9_anagrams.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.dto.backoffice.BackofficePackCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficePackDto;
import com.l9_anagrams.dto.backoffice.BackofficePackUpdateDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.BackofficePackService;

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
@RequestMapping("/api/backoffice/packs")
@Tag(name = "Backoffice packs", description = "Administrative card-pack definitions, slots, and star odds")
@SecurityRequirement(name = "bearerAuth")
public class BackofficePackController {

    private final BackofficePackService service;

    public BackofficePackController(BackofficePackService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all packs", description = "List active and inactive pack definitions.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pack definitions", content = @Content(array = @ArraySchema(schema = @Schema(implementation = BackofficePackDto.class)))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Not found: returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<BackofficePackDto>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a pack definition")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pack definition", content = @Content(schema = @Schema(implementation = BackofficePackDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Pack not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficePackDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a pack definition")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pack created", content = @Content(schema = @Schema(implementation = BackofficePackDto.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Not found: returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "PACK_CODE_TAKEN: code already used by another pack; INVALID_PACK_CONFIGURATION: duplicate slot numbers or rarities, star odds not summing to 1.0000 or without a STAR slot, or a drawable rarity without active cards", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficePackDto> create(@Valid @RequestBody BackofficePackCreateDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a pack definition and replace its slots and star odds")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pack updated", content = @Content(schema = @Schema(implementation = BackofficePackDto.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Pack not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "PACK_CODE_TAKEN: code already used by another pack; INVALID_PACK_CONFIGURATION: duplicate slot numbers or rarities, star odds not summing to 1.0000 or without a STAR slot, or a drawable rarity without active cards", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficePackDto> update(
            @PathVariable Long id,
            @Valid @RequestBody BackofficePackUpdateDto request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @PostMapping("/{id}/retire")
    @Operation(summary = "Retire a pack", description = "Soft-deactivate a pack while preserving opening history.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Pack retired"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Pack not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> retire(@PathVariable Long id) {
        service.retire(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a pack", description = "Physical delete is only allowed if no opening history exists.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Pack deleted"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Pack not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Physical delete blocked by opening history", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore a retired pack")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pack restored", content = @Content(schema = @Schema(implementation = BackofficePackDto.class))),
            @ApiResponse(responseCode = "409", description = "INVALID_PACK_CONFIGURATION: a rarity the pack can draw has no active cards anymore", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Pack not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficePackDto> restore(@PathVariable Long id) {
        return ResponseEntity.ok(service.restore(id));
    }
}
