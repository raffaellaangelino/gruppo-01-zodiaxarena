package com.l9_anagrams.dto.deck;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.SignType;

/** Risposta di lettura e salvataggio di un mazzo (contratto §5.1, più id e updatedAt). */
public record DeckResponse(
        Long id,
        String name,
        Instant updatedAt,
        @JsonInclude(content = JsonInclude.Include.ALWAYS)
        Map<DeckSlot, Long> slots,                 // sempre 8 chiavi, null se vuoto
        boolean valid,
        List<DeckProblem> problems,
        Map<SignType, Integer> elementBalance,     // FIRE, WATER, EARTH, AIR
        Map<Long, EffectiveStats> effectiveStats   // chiave = id della carta
) {

    /**
     * Una regola violata, calcolata dall'engine.
     * element è presente solo per V8, planet (lo slot da aprire, es. SOLE) solo per V4.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DeckProblem(String rule, String code, SignType element, DeckSlot planet) {
    }

    public record EffectiveStats(List<StatContribution> atk, List<StatContribution> def) {
    }

    /** delta è null solo per AIR_ROLL: il valore dei segni d'Aria si tira in partita (2d4 × 2). */
    public record StatContribution(StatSource source, Integer delta) {
    }

    public enum StatSource {
        SIGN_BASE, AIR_ROLL, PLANET, ELEMENT, ADVANTAGE, ASCENDANT, GOD, HOUSE_I
    }
}
