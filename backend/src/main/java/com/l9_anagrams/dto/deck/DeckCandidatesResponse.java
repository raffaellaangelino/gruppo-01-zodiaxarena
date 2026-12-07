package com.l9_anagrams.dto.deck;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.dto.deck.DeckResponse.EffectiveStats;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.SignType;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Carte che si possono mettere in uno slot di un Cielo, con l'anteprima delle conseguenze (contratto §5.3).
 *
 * <p>
 * Il Cielo salvato non cambia.
 */
@Schema(description = "Cards for one slot of a Cielo, with a preview of the result")
public record DeckCandidatesResponse(DeckSlot slot, List<Candidate> items) {

    /**
     * Una carta per lo slot.
     *
     * @param cardId         id della carta del catalogo
     * @param owned          {@code false} solo con {@code includeMissing=true}: la carta non si può usare
     *                       (il salvataggio risponde 422 CARD_NOT_OWNED), serve a pianificare
     * @param effectiveStats bonus fissi della carta in questo Cielo (Fazione, Ascendente, elemento,
     *                       Casa I). Solo per gli slot pianeta
     * @param boosts         solo per lo slot {@code ASCENDANT}: id delle carte del Cielo che ricevono
     *                       il bonus dell'Ascendente
     * @param balanceAfter   carte di gioco per elemento con questa carta nello slot
     * @param makesInvalid   regole violate con questa carta che il Cielo attuale non violava
     *                       (es. {@code ["V8"]}); vuoto se la scelta non peggiora nulla
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Candidate(
            @Schema(example = "45") Long cardId,
            boolean owned,
            EffectiveStats effectiveStats,
            List<Long> boosts,
            Map<SignType, Integer> balanceAfter,
            List<String> makesInvalid) {
    }
}
