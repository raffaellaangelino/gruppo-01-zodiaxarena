package com.l9_anagrams.dto.trade;

/** Carta scambiabile di un altro giocatore (§9.2); missingForMe: chi guarda non ne ha copie. */
public record TradableCardDto(Long cardId, int tradableCopies, boolean missingForMe) {
}
