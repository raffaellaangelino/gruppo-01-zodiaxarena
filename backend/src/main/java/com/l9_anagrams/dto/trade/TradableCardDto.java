package com.l9_anagrams.dto.trade;

/**
 * Carta scambiabile di un altro giocatore (§9.2).
 *
 * @param missingForMe chi guarda non ne ha copie ("TI MANCA")
 */
public record TradableCardDto(Long cardId, int tradableCopies, boolean missingForMe) {
}
