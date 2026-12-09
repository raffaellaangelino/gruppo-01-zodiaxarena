package com.l9_anagrams.controller;

import java.util.List;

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
import com.l9_anagrams.dto.trade.TradableCardDto;
import com.l9_anagrams.dto.trade.TradeAcceptResponseDto;
import com.l9_anagrams.dto.trade.TradeCreateRequestDto;
import com.l9_anagrams.dto.trade.TradeDetailDto;
import com.l9_anagrams.dto.trade.TradeListResponseDto;
import com.l9_anagrams.exception.ApiErrorResponse;
import com.l9_anagrams.service.ExpirationService;
import com.l9_anagrams.service.TradeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Scambi tra amici (contratto §9).
 *
 * <p>
 * L'utente arriva sempre dal token. Gli errori li traduce {@link com.l9_anagrams.exception.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Trades", description = "Card trades between friends: proposals, answers, listings and tradable cards")
@SecurityRequirement(name = "bearerAuth")
public class TradeController {
	private final TradeService tradeService;
	private final ExpirationService expirationService;

	public TradeController(TradeService tradeService, ExpirationService expirationService) {
		this.tradeService = tradeService;
		this.expirationService = expirationService;
	}

	@GetMapping("/trades")
	@Operation(summary = "List my trades", description = "RECEIVED: pending trades where I am the recipient. SENT: pending trades I proposed. CLOSED: every non-pending trade, in both directions. Newest first.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Trade list", content = @Content(schema = @Schema(implementation = TradeListResponseDto.class))),
			@ApiResponse(responseCode = "400", description = "Invalid trade box", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<TradeListResponseDto> list(
			@Parameter(description = "Trade box", schema = @Schema(allowableValues = { "RECEIVED", "SENT", "CLOSED" })) @RequestParam("box") String box,
			@AuthenticationPrincipal AppUserPrincipal user) {
		// Scadenze prima della transazione della richiesta: con REPEATABLE READ (MySQL) una transazione
		// già aperta non vedrebbe gli EXPIRED appena salvati (B3)
		expirationService.expireDueFor(user.userId());
		return ResponseEntity.ok(tradeService.list(user.email(), box));
	}

	@GetMapping("/players/{id}/tradable-cards")
	@Operation(summary = "List a friend's tradable cards", description = "Cards the given friend can give (tradableCopies > 0), with missingForMe when I own no copy.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Tradable cards", content = @Content(array = @ArraySchema(schema = @Schema(implementation = TradableCardDto.class)))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "403", description = "NOT_FRIENDS: the player is not my friend", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Player not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<List<TradableCardDto>> tradableCards(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(tradeService.tradableCards(user.email(), id));
	}

	@PostMapping("/trades")
	@Operation(summary = "Propose a trade", description = "Propose 1-5 cards per side to a friend. give and receive are from the proposer's point of view; cardId is the catalog card id.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Trade created", content = @Content(schema = @Schema(implementation = TradeDetailDto.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed (repeated cardId, quantity < 1)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "403", description = "NOT_FRIENDS", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Recipient not found", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "CANNOT_TRADE_SELF", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "422", description = "TRADE_SIZE, CARD_NOT_TRADABLE or NOT_ENOUGH_COPIES", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<TradeDetailDto> create(
			@Valid @RequestBody TradeCreateRequestDto request,
			@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.status(HttpStatus.CREATED).body(tradeService.create(user.email(), request));
	}

	@GetMapping("/trades/{id}")
	@Operation(summary = "Get a trade", description = "A trade I take part in, with the consequences for me (newForMe, lastCopy).")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Trade detail", content = @Content(schema = @Schema(implementation = TradeDetailDto.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Trade not found or not mine", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<TradeDetailDto> get(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		expirationService.expireTrade(id);
		return ResponseEntity.ok(tradeService.get(user.email(), id));
	}

	@PostMapping("/trades/{id}/accept")
	@Operation(summary = "Accept a trade", description = "Recipient only. Re-checks friendship and tradable copies of both players, then moves all cards in one transaction, or none.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Trade completed", content = @Content(schema = @Schema(implementation = TradeAcceptResponseDto.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Trade not found or I am not the recipient", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "TRADE_NO_LONGER_VALID, reason in fieldErrors.reason (WITHDRAWN, DECLINED, EXPIRED, CARD_NO_LONGER_AVAILABLE, NO_LONGER_FRIENDS...)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<TradeAcceptResponseDto> accept(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		return ResponseEntity.ok(tradeService.accept(user.email(), id));
	}

	@PostMapping("/trades/{id}/decline")
	@Operation(summary = "Decline a trade", description = "Recipient only, pending trades only.")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Trade declined"),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Trade not found or I am not the recipient", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "TRADE_NO_LONGER_VALID: the trade is not pending (reason EXPIRED after 7 days)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<Void> decline(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		tradeService.decline(user.email(), id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/trades/{id}/withdraw")
	@Operation(summary = "Withdraw a trade", description = "Proposer only, pending trades only.")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Trade withdrawn"),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Trade not found or I am not the proposer", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "TRADE_NO_LONGER_VALID: the trade is not pending (reason EXPIRED after 7 days)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	public ResponseEntity<Void> withdraw(
			@PathVariable("id") Long id,
			@AuthenticationPrincipal AppUserPrincipal user) {
		tradeService.withdraw(user.email(), id);
		return ResponseEntity.noContent().build();
	}
}
