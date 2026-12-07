package com.l9_anagrams.dto.deck;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.SignType;

/**
 * Risposta di lettura e salvataggio di un mazzo (contratto §5.1, più {@code id} e {@code updatedAt}).
 *
 * @param slots          sempre 8 chiavi; {@code null} per uno slot vuoto
 * @param elementBalance carte di gioco per elemento, sempre con le 4 chiavi
 * @param effectiveStats bonus fissi per id della carta del catalogo
 */
public record DeckResponse(
        Long id,
        String name,
        Instant updatedAt,
        @JsonInclude(content = JsonInclude.Include.ALWAYS)
        Map<DeckSlot, Long> slots,
        boolean valid,
        List<DeckProblem> problems,
        Map<SignType, Integer> elementBalance,
        Map<Long, EffectiveStats> effectiveStats
) {

    /**
     * Una regola violata, calcolata dall'engine.
     *
     * @param element solo per V8
     * @param planet  solo per V4: lo slot da aprire, ad esempio {@code SOLE}
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DeckProblem(String rule, String code, SignType element, DeckSlot planet) {
    }

    public record EffectiveStats(List<StatContribution> atk, List<StatContribution> def) {
    }

    /** @param delta {@code null} solo per {@code AIR_ROLL}: il valore dei segni d'Aria si tira in partita (2d4 × 2) */
    public record StatContribution(StatSource source, Integer delta) {
    }

    public enum StatSource {
        SIGN_BASE, AIR_ROLL, PLANET, ELEMENT, ADVANTAGE, ASCENDANT, GOD, HOUSE_I
    }
}
