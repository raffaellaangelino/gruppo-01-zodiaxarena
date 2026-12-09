package com.l9_anagrams.game.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.l9_anagrams.game.engine.DeckStatsCalculator;
import com.l9_anagrams.game.stats.DeckStatsInput;
import com.l9_anagrams.game.stats.DeckStatsResult;

/**
 * Statistiche effettive delle carte in un mazzo (bonus di elemento, Dio, Ascendente, Casa I),
 * chiamata solo dal backend (protetta da X-API-KEY). Le carte possono essere anche candidate
 * per uno slot: non si valida il mazzo.
 */
@RestController
@RequestMapping("/api/deck-stats")
public class DeckStatsController {

	private final DeckStatsCalculator calculator = new DeckStatsCalculator();

	@PostMapping("")
	public ResponseEntity<DeckStatsResult> deckStats(@RequestBody DeckStatsInput input) {
		return ResponseEntity.ok(calculator.calculate(input));
	}
}
