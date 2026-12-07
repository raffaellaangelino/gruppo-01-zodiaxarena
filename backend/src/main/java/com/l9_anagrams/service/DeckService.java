package com.l9_anagrams.service;

import com.l9_anagrams.dto.DeckValidationDto;
import com.l9_anagrams.dto.deck.DeckCandidatesResponse;
import com.l9_anagrams.dto.deck.DeckListResponse;
import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.dto.deck.DeckSaveRequest;
import com.l9_anagrams.dto.deck.DeckValidateResponse;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.exception.RuleViolationException;

/**
 * Mazzi del giocatore (contratto §5).
 *
 * <p>
 * Il backend controlla solo i dati dell'utente: proprietà del mazzo, limite di {@link #MAX_DECKS},
 * possesso delle carte (V6) e tipo di carta per slot. Le regole di gioco e le statistiche effettive
 * le decide l'engine a ogni lettura e salvataggio: se non risponde, ogni metodo fallisce con
 * 503 ENGINE_UNAVAILABLE (o 502 INVALID_ENGINE_RESPONSE se la risposta non ha senso).
 * Un mazzo inesistente o di un altro giocatore dà sempre 404 (contratto §1).
 */
public interface DeckService {

    /** Mazzi per giocatore in fase 1. */
    int MAX_DECKS = 3;

    /**
     * Mazzi del giocatore, dal più recente. Chiede l'esito all'engine per ognuno.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se l'utente non ha un giocatore
     */
    DeckListResponse listDecks(String email);

    /** @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il mazzo non esiste o non è del giocatore */
    DeckResponse getDeck(String email, Long deckId);

    /**
     * Crea un mazzo, anche incompleto: un Cielo non valido si salva come bozza (§5.2).
     *
     * @throws ConflictException      409 DECK_LIMIT_REACHED se il giocatore ha già {@link #MAX_DECKS} mazzi
     * @throws RuleViolationException 422 CARD_NOT_OWNED se una carta non è posseduta, o è indicata più volte
     *                                delle copie possedute (V6)
     * @throws RuleViolationException 422 INVALID_SLOT se un Ascendente è in uno slot pianeta, o viceversa
     */
    DeckResponse createDeck(String email, DeckSaveRequest request);

    /**
     * Sostituisce nome e carte del mazzo. Blocca il giocatore come il riciclo (§4.4), così un
     * riciclo in parallelo non consuma una copia che sta entrando nel Cielo.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il mazzo non esiste o non è del giocatore
     * @throws RuleViolationException    422 CARD_NOT_OWNED se una carta non è posseduta (V6)
     * @throws RuleViolationException    422 INVALID_SLOT se una carta è nello slot del tipo sbagliato
     */
    DeckResponse updateDeck(String email, Long deckId, DeckSaveRequest request);

    /**
     * Cancella un mazzo. Le sfide in attesa non ne risentono: usano la copia fatta alla creazione.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il mazzo non esiste o non è del giocatore
     * @throws ConflictException         409 LAST_DECK se è l'unico mazzo del giocatore
     */
    void deleteDeck(String email, Long deckId);

    /**
     * Esito ufficiale di un Cielo non salvato (§5.4): il mazzo esiste solo in memoria.
     *
     * <p>
     * Stessi controlli del salvataggio, poi l'esito dell'engine. Rispetto a GET aggiunge
     * V1 {@code FACTION_MISSING} se il giocatore non ha una Fazione.
     *
     * @throws RuleViolationException 422 CARD_NOT_OWNED se una carta non è posseduta (V6)
     * @throws RuleViolationException 422 INVALID_SLOT se una carta è nello slot del tipo sbagliato
     */
    DeckValidateResponse validateDraft(String email, DeckSaveRequest request);

    /**
     * Carte per uno slot di un Cielo salvato (§5.3), con l'anteprima delle conseguenze.
     *
     * <p>
     * Per ogni candidata: statistiche effettive in questo Cielo (o, per l'Ascendente, le carte che
     * potenzia), equilibrio degli elementi e regole che la scelta farebbe violare. Il Cielo salvato
     * non cambia.
     *
     * @param includeMissing anche le carte attive non possedute, con {@code owned=false}: servono a
     *                       pianificare, il salvataggio le rifiuta
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il mazzo non esiste o non è del giocatore
     */
    DeckCandidatesResponse candidates(String email, Long deckId, DeckSlot slot, boolean includeMissing);

    /**
     * Regole di gioco (V2, V3, V4, V8) su un mazzo già salvato, decise dall'engine.
     *
     * <p>
     * La usano le sfide ({@link ChallengeDeckService}) prima di copiare il mazzo. V1 (Fazione) la
     * controlla chi chiama.
     *
     * @return in {@code violations} i problemi nel formato {@code "V8: ELEMENT_MISSING EARTH"}
     *         o {@code "V4: PLANET_MISSING SOLE"}
     */
    DeckValidationDto validateDeck(Player player, Deck deck);
}
