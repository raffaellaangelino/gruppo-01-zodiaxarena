package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.CardDefinitionResponseDto;
import com.l9_anagrams.dto.CardDetailDto;

public interface CardDefinitionService {

	public List<CardDefinitionResponseDto> getAll();

	/**
	 * Dettaglio di una carta per il giocatore autenticato (§4.3): valori stampati, elemento, copie
	 * possedute e pacchetti da cui esce. 404 se la carta non esiste.
	 */
	public CardDetailDto getDetail(Long appUserId, Long cardId);
}
