package com.l9_anagrams.dto;

import java.util.List;

import com.l9_anagrams.dto.deck.DeckResponse.EffectiveStats;
import com.l9_anagrams.entity.SignType;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Dettaglio di una carta per il giocatore autenticato (GET /api/cards/{id}/detail, contratto §4.3).
 * Tutti i numeri vengono dal catalogo, dalla collezione e dai pacchetti: il frontend non rifà i conti.
 *
 * @param card           la carta del catalogo
 * @param statsExplained i valori stampati sulla carta: base del segno (AIR_ROLL senza valore per i
 *                       segni d'Aria) e bonus del pianeta. null per gli Ascendenti, che non hanno
 *                       statistiche. I bonus che la carta riceve in un Cielo sono in §5.1 / §5.3
 * @param element        vantaggi e abilità dell'elemento del segno
 * @param owned          le copie del giocatore
 * @param howToObtain    i pacchetti in vendita che possono farla uscire
 */
public record CardDetailDto(
		CardDefinitionResponseDto card,
		EffectiveStats statsExplained,
		Element element,
		Owned owned,
		HowToObtain howToObtain) {

	/**
	 * @param beats    l'elemento che questo batte
	 * @param beatenBy l'elemento che batte questo
	 * @param ability  codice dell'abilità dell'elemento (FIRE_ATK_1, WATER_DEF_1,
	 *                 EARTH_PV_DAMAGE_MINUS_1, AIR_RANDOM_STATS)
	 */
	public record Element(
			@Schema(example = "EARTH") SignType beats,
			@Schema(example = "WATER") SignType beatenBy,
			@Schema(example = "FIRE_ATK_1") String ability) {
	}

	/**
	 * @param quantity         copie possedute (0 se nessuna)
	 * @param inDeck           almeno una copia è in un Cielo
	 * @param recyclableCopies copie che il riciclo accetta adesso (mai l'ultima, mai quelle nel Cielo)
	 * @param recycleValueEach crediti per ogni copia riciclata
	 */
	public record Owned(
			@Schema(example = "2") int quantity,
			boolean inDeck,
			@Schema(example = "1") int recyclableCopies,
			@Schema(example = "60") int recycleValueEach) {
	}

	/**
	 * @param packs    codici dei pacchetti in vendita che possono farla uscire, in ordine di vetrina
	 * @param starOdds probabilità più alta, tra questi pacchetti, che una Stella sia della rarità della
	 *                 carta; null se nessuna Stella la può dare
	 */
	public record HowToObtain(
			@Schema(example = "[\"COSTELLAZIONE\", \"ZENIT\", \"LUNA_PIENA\"]") List<String> packs,
			@Schema(example = "0.08") Double starOdds) {
	}
}
