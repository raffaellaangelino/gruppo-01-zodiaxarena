package com.l9_anagrams.auth.dto;

import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.God;

/**
 * Anteprima del kit di benvenuto, prima di creare l'account.
 *
 * @param sunSign         nome del segno solare, come in {@code sign.name}
 * @param proposedFaction il Dio dell'elemento del segno solare
 */
public record RegistrationPreviewResponseDto(
		String sunSign,
		SignType element,
		God proposedFaction,
		WelcomeCounts welcomeCounts) {

	public record WelcomeCounts(long credits, int creatureCards, int ascendants) {
	}
}