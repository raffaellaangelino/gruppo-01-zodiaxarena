package com.l9_anagrams.game.api;

import com.l9_anagrams.game.validation.DeckInput;
import com.l9_anagrams.game.validation.DeckValidationResult;
import com.l9_anagrams.game.validation.DeckValidator;
import org.springframework.stereotype.Service;

/** Espone {@link DeckValidator} come bean, per POST /api/validate-deck. */
@Service
public class DeckValidationService {

	private final DeckValidator validator = new DeckValidator();

	public DeckValidationResult validate(DeckInput deck) {
		return validator.validate(deck);
	}

}
