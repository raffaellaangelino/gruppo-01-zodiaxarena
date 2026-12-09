package com.l9_anagrams.dto;

import java.time.LocalDateTime;

/**
 * Una carta della collezione, con tutte le copie possedute.
 *
 * @param cardId         id del catalogo
 * @param tradableCopies copie fuori dai mazzi, senza l'ultima copia del Sole iniziale
 * @param inOpenTrade    offerta in almeno uno scambio PENDING (le copie non sono bloccate)
 * @param isNew          almeno una copia non ancora vista
 * @param starter        non ancora calcolato: sempre {@code false}
 * @param obtainedAt     non ancora calcolato: sempre {@code null}
 */
public record CollectionCardDto(
        Long cardId,
        int quantity,
        int tradableCopies,
        boolean inDeck,
        boolean inOpenTrade,
        boolean isNew,
        boolean starter,
        LocalDateTime obtainedAt) {
}
