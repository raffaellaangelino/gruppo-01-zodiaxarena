package com.l9_anagrams.dto.deck;

import java.util.Map;

import com.l9_anagrams.entity.DeckSlot;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Richiesta di creazione o salvataggio di un mazzo (contratto §5).
 *
 * <p>
 * Controlla solo la forma: le regole V1-V8 le valuta il service, perché un mazzo incompleto deve
 * poter essere salvato come bozza.
 *
 * @param slots id della {@code CardDefinition} per slot; {@code null} per uno slot vuoto
 */
public record DeckSaveRequest(
        @NotBlank @Size(max = 40) String name,
        @NotNull Map<DeckSlot, Long> slots
) {
}
