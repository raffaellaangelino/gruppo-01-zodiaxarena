package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.CardDefinitionResponseDto;
import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.exception.ResourceNotFoundException;

/** Catalogo delle carte visto dal giocatore. */
public interface CardDefinitionService {

	/** Solo le carte attive. */
	public List<CardDefinitionResponseDto> getAll();

	/**
	 * Dettaglio di una carta (§4.3): valori stampati, elemento, copie possedute e pacchetti da cui esce.
	 *
	 * <p>
	 * Anche una carta disattivata ha il suo dettaglio, perché chi la possiede la vede ancora nella
	 * collezione; in quel caso non esce da nessun pacchetto.
	 *
	 * @param appUserId da {@code AppUserPrincipal.userId()}
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la carta o il giocatore non esistono
	 */
	public CardDetailDto getDetail(Long appUserId, Long cardId);
}
