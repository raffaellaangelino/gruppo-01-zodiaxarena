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

import com.l9_anagrams.dto.backoffice.BackofficeCardCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardUpdateDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.BackofficeCardService;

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
@RequestMapping("/api/backoffice/cards")
@Tag(name = "Backoffice cards", description = "Administrative card-definition management")
@SecurityRequirement(name = "bearerAuth")
public class BackofficeCardController {

    private final BackofficeCardService service;

    public BackofficeCardController(BackofficeCardService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all card definitions", description = "List active and inactive card definitions for backoffice administration.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Card definitions", content = @Content(array = @ArraySchema(schema = @Schema(implementation = BackofficeCardDto.class)))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Not found: returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<BackofficeCardDto>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a card definition")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Card definition", content = @Content(schema = @Schema(implementation = BackofficeCardDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Card definition not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficeCardDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a card definition")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Card definition created", content = @Content(schema = @Schema(implementation = BackofficeCardDto.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sign or planet not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CARD_DEFINITION_ALREADY_EXISTS: another card has the same planet and sign (or the same ascendant sign); INVALID_CARD_DEFINITION: house/planet inconsistent with the type; CARD_REQUIRED_BY_GAME (update only): changing type, sign or planet of a card the game needs", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficeCardDto> create(@Valid @RequestBody BackofficeCardCreateDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a card definition")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Card definition updated", content = @Content(schema = @Schema(implementation = BackofficeCardDto.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Card, sign or planet not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CARD_DEFINITION_ALREADY_EXISTS: another card has the same planet and sign (or the same ascendant sign); INVALID_CARD_DEFINITION: house/planet inconsistent with the type; CARD_REQUIRED_BY_GAME (update only): changing type, sign or planet of a card the game needs", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficeCardDto> update(
            @PathVariable Long id,
            @Valid @RequestBody BackofficeCardUpdateDto request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a card definition", description = "Set active=false while preserving historical references. Inactive cards leave the public catalog, the packs and the welcome cards. Cards the game needs cannot be deactivated.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Card definition deactivated"),
            @ApiResponse(responseCode = "409", description = "CARD_REQUIRED_BY_GAME: Sun card, card of Ermes' training deck, last active ascendant, or last active card of a rarity that a pack on sale can draw", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Card definition not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> softDelete(@PathVariable Long id) {
        service.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore a soft-deleted card definition")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Card definition restored", content = @Content(schema = @Schema(implementation = BackofficeCardDto.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Card definition not found; also returned to non-admin users, so the backoffice is not revealed", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BackofficeCardDto> restore(@PathVariable Long id) {
        return ResponseEntity.ok(service.restore(id));
    }
}
