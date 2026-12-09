package com.l9_anagrams.service;

import com.l9_anagrams.dto.FriendListDto;
import com.l9_anagrams.dto.FriendRequestCreatedDto;
import com.l9_anagrams.dto.FriendRequestListDto;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;

/**
 * Amicizie e richieste d'amicizia.
 *
 * <p>
 * Una sola riga per coppia di giocatori, salvata con l'id più basso in {@code playerLow}: vale sia per
 * la richiesta sia per l'amicizia. Rifiuto e ritiro cancellano la riga, così si può chiedere di nuovo.
 * L'altro giocatore riceve un evento SSE dopo il commit. Una richiesta che non riguarda il giocatore
 * dà 404, come una inesistente.
 *
 * <p>
 * {@code appUserId} viene sempre da {@code AppUserPrincipal.userId()}.
 */
public interface FriendshipService {

    /**
     * Manda una richiesta d'amicizia.
     *
     * @throws ConflictException         409 CANNOT_FRIEND_SELF se il destinatario è il giocatore stesso
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il destinatario non esiste
     * @throws ConflictException         409 FRIENDSHIP_ALREADY_EXISTS se sono già amici o c'è una richiesta
     *                                   in attesa, in qualunque direzione
     */
    FriendRequestCreatedDto create(Long appUserId, Long addresseeId);

    FriendListDto listFriends(Long appUserId);

    /**
     * Toglie un amico. L'altro giocatore riceve {@code FRIEND_REMOVED}.
     *
     * @param playerId l'amico da togliere, non l'id dell'amicizia
     * @throws ConflictException         409 CANNOT_FRIEND_SELF se è il giocatore stesso
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se i due non sono amici
     */
    void removeFriend(Long appUserId, Long playerId);

    /**
     * Accetta una richiesta ricevuta.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la richiesta non esiste o non è rivolta al giocatore
     * @throws ConflictException         409 FRIEND_REQUEST_NOT_PENDING se è già stata accettata
     */
    void accept(Long appUserId, Long friendshipId);

    /**
     * Rifiuta una richiesta ricevuta, cancellandola.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la richiesta non esiste o non è rivolta al giocatore
     * @throws ConflictException         409 FRIEND_REQUEST_NOT_PENDING se è già stata accettata
     */
    void decline(Long appUserId, Long friendshipId);

    /**
     * Ritira una richiesta mandata, cancellandola.
     *
     * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la richiesta non esiste o non è del giocatore
     * @throws ConflictException         409 FRIEND_REQUEST_NOT_PENDING se è già stata accettata
     */
    void withdraw(Long appUserId, Long friendshipId);

    /**
     * Richieste in attesa.
     *
     * @param box {@code SENT} o {@code RECEIVED}, senza distinguere maiuscole e minuscole
     * @throws IllegalArgumentException 400 VALIDATION_ERROR se la casella non è una delle due
     */
    FriendRequestListDto listRequests(Long appUserId, String box);
}
