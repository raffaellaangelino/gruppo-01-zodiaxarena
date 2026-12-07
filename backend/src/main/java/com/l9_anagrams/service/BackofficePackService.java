package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.backoffice.BackofficePackCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficePackDto;
import com.l9_anagrams.dto.backoffice.BackofficePackUpdateDto;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;

/**
 * Pacchetti del Negozio gestiti dal backoffice: prezzo, limiti, slot e probabilità della Stella.
 *
 * <p>
 * Una configurazione si salva solo se il Negozio la può davvero vendere: probabilità della Stella
 * che sommano a 1 e almeno una carta attiva per ogni rarità che il pacchetto può far uscire.
 */
public interface BackofficePackService {

    /** Tutti i pacchetti, anche quelli ritirati. */
    List<BackofficePackDto> getAll();

    /** @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il pacchetto non esiste */
    BackofficePackDto getById(Long id);

    /**
     * Crea un pacchetto. Il codice si salva in maiuscolo.
     *
     * @throws ConflictException 409 PACK_CODE_TAKEN se il codice è già usato
     * @throws ConflictException 409 INVALID_PACK_CONFIGURATION se slot o probabilità non sono validi
     */
    BackofficePackDto create(BackofficePackCreateDto request);

    /**
     * Sostituisce dati, slot e probabilità del pacchetto.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il pacchetto non esiste
     * @throws ConflictException         409 PACK_CODE_TAKEN se il codice è di un altro pacchetto
     * @throws ConflictException         409 INVALID_PACK_CONFIGURATION se slot o probabilità non sono validi
     */
    BackofficePackDto update(Long id, BackofficePackUpdateDto request);

    /**
     * Toglie il pacchetto dal Negozio, mantenendo lo storico delle aperture.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il pacchetto non esiste
     */
    void retire(Long id);

    /**
     * Rimette in vendita un pacchetto ritirato.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il pacchetto non esiste
     * @throws ConflictException         409 INVALID_PACK_CONFIGURATION se nel frattempo una sua rarità è
     *                                   rimasta senza carte attive
     */
    BackofficePackDto restore(Long id);

    /**
     * Cancella un pacchetto mai aperto, con i suoi slot e le sue probabilità.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il pacchetto non esiste
     * @throws ConflictException         409 CONFLICT se qualcuno l'ha già aperto: va ritirato
     */
    void delete(Long id);
}
