package com.l9_anagrams.game.api;

import com.l9_anagrams.game.validation.DeckInput;
import com.l9_anagrams.game.validation.DeckValidationResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Validazione di un mazzo secondo le regole di gioco, chiamata solo dal backend (protetta da X-API-KEY).
 * Risponde sempre 200: un mazzo non valido è un esito, non un errore della richiesta.
 */
@RestController
@RequestMapping("/api/validate-deck")
public class DeckValidationController {

	private final DeckValidationService deckValidationService;

	DeckValidationController(DeckValidationService deckValidationService) {
		this.deckValidationService = deckValidationService;
	}

	@PostMapping("")
	public ResponseEntity<DeckValidationResult> validateDeck(@RequestBody DeckInput deck) {
		return ResponseEntity.ok(deckValidationService.validate(deck));
	}

}
