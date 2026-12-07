package com.l9_anagrams.service;

import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.dto.CollectionProgressDto;
import com.l9_anagrams.dto.CollectionResponseDto;
import com.l9_anagrams.dto.CollectionSeenRequestDto;
import com.l9_anagrams.dto.RecycleRequestDto;
import com.l9_anagrams.dto.RecycleResponseDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ResourceNotFoundException;

/**
 * Collezione del giocatore: copie possedute, doppioni e riciclo.
 *
 * <p>
 * Le regole del riciclo valgono ovunque si contino i doppioni: mai l'ultima copia di una carta,
 * mai una copia in un Cielo; si riciclano per prime le copie più recenti.
 */
public interface PlayerCardService {

    /**
     * Collezione (§4.2): carte possedute con copie scambiabili e riciclabili, progressi e valore dei doppioni.
     *
     * @param appUserId da {@code AppUserPrincipal.userId()}
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
     */
    public CollectionResponseDto getCollection(Long appUserId);

    /** Progressi della collezione (§4.2, §10.3): creature e Ascendenti diversi posseduti sulle carte attive. */
    public CollectionProgressDto progress(Long playerId);

    /**
     * Ricicla doppioni in cambio di crediti (§4.4). Se una voce non è riciclabile non si ricicla niente.
     *
     * <p>
     * Le copie restano salvate con {@code recycled_at}, per lo storico. Le proposte di scambio aperte
     * che non sono più coperte diventano non valide (D-023).
     *
     * @param request le carte da riciclare oppure {@code all: true}, non entrambi
     * @throws IllegalArgumentException  400 VALIDATION_ERROR se la richiesta ha entrambe le modalità o nessuna
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
     * @throws ApiException              422 CANNOT_RECYCLE_LAST_COPY se per una carta si chiedono più copie
     *                                   di quelle riciclabili
     */
    public RecycleResponseDto recycle(Long appUserId, RecycleRequestDto request);

    /**
     * Segna come viste le carte indicate (§4.2): {@code GET /api/collection} non le mostra più con {@code isNew}.
     *
     * <p>
     * Idempotente; id ripetuti contano una volta; id sconosciuti o di carte che il giocatore non possiede
     * si ignorano.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
     */
    public void markSeen(Long appUserId, CollectionSeenRequestDto request);

    /**
     * Le copie di una carta del giocatore (§4.3), con le stesse regole del riciclo.
     *
     * @return quantità 0 se il giocatore non possiede la carta
     */
    public CardDetailDto.Owned ownership(Long playerId, CardDefinition card);
}
