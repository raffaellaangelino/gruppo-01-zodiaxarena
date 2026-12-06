package com.l9_anagrams.game.model;

import com.l9_anagrams.game.domain.PlayerSide;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Un evento nel log della partita, nell'ordine in cui accade.
 *
 * @param type    {@code match_started}, {@code deck_shuffled}, {@code card_drawn},
 *                {@code card_entered_play}, {@code round_started}, {@code attack},
 *                {@code damage_taken}, {@code card_defeated}, {@code pv_damage} o {@code match_ended}
 * @param round   il round, 0 per gli eventi prima del primo round
 * @param player  il lato coinvolto, null per gli eventi di tutta la partita
 * @param card    la {@link com.l9_anagrams.game.domain.Card#label() label} della carta, se c'è
 * @param details i valori dell'evento, nell'ordine in cui sono stati aggiunti
 */
public record GameEvent(String type, int round, PlayerSide player, String card, Map<String, Object> details) {
	public GameEvent {
		details = Collections.unmodifiableMap(new LinkedHashMap<>(details));
	}
}