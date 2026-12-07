package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.backoffice.BackofficeCardCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardUpdateDto;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;

/**
 * Catalogo delle carte gestito dal backoffice.
 *
 * <p>
 * Ogni modifica finisce nell'audit. Le carte non si cancellano mai: si disattivano, così chi le
 * possiede continua a vederle nella collezione.
 */
public interface BackofficeCardService {

    /** Tutte le carte, anche quelle disattivate. */
    List<BackofficeCardDto> getAll();

    /** @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la carta non esiste */
    BackofficeCardDto getById(Long id);

    /**
     * Crea una carta attiva. Il codice stabile si ricava da tipo, segno, pianeta e Casa.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il segno o il pianeta non esistono
     * @throws ConflictException         409 INVALID_CARD_DEFINITION se Casa e pianeta non sono coerenti col tipo
     * @throws ConflictException         409 CARD_DEFINITION_ALREADY_EXISTS se esiste già la carta per lo stesso
     *                                   pianeta e segno, o l'Ascendente dello stesso segno
     */
    BackofficeCardDto create(BackofficeCardCreateDto request);

    /**
     * Modifica una carta. Un numero vuoto lascia quello attuale.
     *
     * <p>
     * Cambiare tipo, segno o pianeta di una carta attiva equivale a toglierla dal gioco, quindi
     * vale lo stesso controllo di {@link #softDelete}.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la carta, il segno o il pianeta non esistono
     * @throws ConflictException         409 INVALID_CARD_DEFINITION se Casa e pianeta non sono coerenti col tipo
     * @throws ConflictException         409 CARD_DEFINITION_ALREADY_EXISTS se la nuova identità è di un'altra carta
     * @throws ConflictException         409 CARD_REQUIRED_BY_GAME se la carta serve al gioco
     */
    BackofficeCardDto update(Long id, BackofficeCardUpdateDto request);

    /**
     * Disattiva una carta: non esce più dai pacchetti. Su una carta già disattivata non fa nulla.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la carta non esiste
     * @throws ConflictException         409 CARD_REQUIRED_BY_GAME se è una carta del Sole, del mazzo di Ermes,
     *                                   l'ultimo Ascendente attivo o l'ultima carta di una rarità in vendita
     */
    void softDelete(Long id);

    /** @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la carta non esiste */
    BackofficeCardDto restore(Long id);
}
