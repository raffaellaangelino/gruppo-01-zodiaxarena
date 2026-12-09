package com.l9_anagrams.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Richiesta di {@code POST /api/collection/seen} (contratto §4.2): {@code { "cardIds": [9, 12] }}.
 *
 * <p>
 * Sono id del catalogo ({@code CardDefinition}), come {@code cardId} in {@code GET /api/collection}.
 * Lista vuota e id ripetuti sono ammessi; id {@code null}, negativi o più di {@link #MAX_CARDS} danno 400.
 */
@Schema(description = "Catalog card ids the player has just seen in the collection")
public record CollectionSeenRequestDto(
        @NotNull
        @Size(max = MAX_CARDS)
        @ArraySchema(schema = @Schema(example = "9"), maxItems = MAX_CARDS)
        List<@NotNull @Positive Long> cardIds) {

    /** Più delle carte del catalogo con ampio margine: basta per segnare tutta la collezione. */
    public static final int MAX_CARDS = 500;
}
