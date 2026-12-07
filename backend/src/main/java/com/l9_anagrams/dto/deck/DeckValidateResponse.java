package com.l9_anagrams.dto.deck;

import java.util.List;
import java.util.Map;

import com.l9_anagrams.dto.deck.DeckResponse.DeckProblem;
import com.l9_anagrams.entity.SignType;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Esito ufficiale di un Cielo non salvato (contratto §5.4).
 *
 * @param problems gli stessi codici di {@code GET /api/decks/{id}}; in più V1 {@code FACTION_MISSING}, in testa,
 *                 se il giocatore non ha ancora scelto la Fazione (senza non si gioca una sfida)
 */
@Schema(description = "Official result for an unsaved Cielo: same problems as a saved one, plus V1")
public record DeckValidateResponse(
        boolean valid,
        List<DeckProblem> problems,
        @Schema(description = "Play cards per element, always with the 4 keys")
        Map<SignType, Integer> elementBalance) {
}
