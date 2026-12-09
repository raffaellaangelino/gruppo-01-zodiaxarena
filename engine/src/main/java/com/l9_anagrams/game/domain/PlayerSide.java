package com.l9_anagrams.game.domain;

/**
 * Lato del giocatore in partita e nel log: A è {@code player1} della richiesta, B è {@code player2}.
 * Gli errori sul mazzo usano invece {@link com.l9_anagrams.game.exception.DeckOwner}.
 */
public enum PlayerSide {
	A,
	B
}