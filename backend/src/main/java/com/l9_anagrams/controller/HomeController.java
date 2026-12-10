package com.l9_anagrams.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.home.HomeResponseDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.ExpirationService;
import com.l9_anagrams.service.HomeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("api/home")
@Tag(name = "Home", description = "Everything the Home page needs in one call")
@SecurityRequirement(name = "bearerAuth")
public class HomeController {
	private final HomeService homeService;
	private final ExpirationService expirationService;

	public HomeController(HomeService homeService, ExpirationService expirationService) {
		this.homeService = homeService;
		this.expirationService = expirationService;
	}

	@GetMapping
	@Operation(summary = "Get the Home data", description = "Rewarded challenges, waiting items, deck in use, missions, packs and full moon. "
			+ "Set includeDeck=false to skip loading and validating the deck.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Home data", content = @Content(schema = @Schema(implementation = HomeResponseDto.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Player profile not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<HomeResponseDto> getHome(@AuthenticationPrincipal AppUserPrincipal user,
			@RequestParam(defaultValue = "true") boolean includeDeck) {
		// «Ti aspettano» senza sfide e scambi già scaduti (B3)
		expirationService.expireDueFor(user.userId());
		return ResponseEntity.ok(homeService.getHome(user.email(), user.userId(), includeDeck));
	}
}
