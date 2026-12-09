package com.l9_anagrams.game.exception;

/**
 * Body della risposta 400 quando una partita parte con un mazzo non valido.
 *
 * @param player  il giocatore con il mazzo non valido
 * @param message i problemi in forma leggibile, ad esempio
 *                "PLAYER1 has an invalid deck: V8 ELEMENT_MISSING ARIA"
 */
public record DeckValidationError(DeckOwner player, String message) {
}