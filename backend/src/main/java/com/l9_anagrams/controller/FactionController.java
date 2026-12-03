package com.l9_anagrams.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.dto.faction.FactionInfoDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.FactionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/factions")
@Tag(name = "Factions", description = "Gods of the current phase")
@SecurityRequirement(name = "bearerAuth")
public class FactionController {
	private final FactionService factionService;

	public FactionController(FactionService factionService) {
		this.factionService = factionService;
	}

	@GetMapping
	@Operation(summary = "List factions", description = """
			The four gods of phase 1 (Ade arrives with phase 2), with their element and the ATK/DEF bonus they \
			give to each creature of that element when it enters play. Codes and values only: texts are up to the frontend.""")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Factions", content = @Content(array = @ArraySchema(schema = @Schema(implementation = FactionInfoDto.class)))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<List<FactionInfoDto>> list() {
		return ResponseEntity.ok(factionService.listFactions());
	}
}
