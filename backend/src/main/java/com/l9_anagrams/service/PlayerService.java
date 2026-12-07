package com.l9_anagrams.service;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.dto.PlayerSettingsDto;
import com.l9_anagrams.exception.ConflictException;

/**
 * Dati del giocatore autenticato: riepilogo, impostazioni e nickname.
 *
 * <p>
 * {@code playerId} viene sempre da {@code AppUserPrincipal.userId()}. Tutti i metodi danno
 * 404 RESOURCE_NOT_FOUND se il giocatore non esiste.
 */
public interface PlayerService {

    /** Riepilogo del giocatore (§3.1), con notifiche non lette e contatori di quello che lo aspetta. */
    public PlayerResponseDto getMe(Long playerId);

    /** Impostazioni del giocatore (contratto §14). */
    public PlayerSettingsDto getSettings(Long playerId);

    /** Sostituisce tutte le impostazioni e restituisce quelle salvate. */
    public PlayerSettingsDto updateSettings(Long playerId, PlayerSettingsDto settings);

    /**
     * Cambia il nickname, senza limiti al numero di cambi. Si salva come scritto; l'unicità
     * ignora maiuscole e minuscole, come alla registrazione.
     *
     * @throws ConflictException 409 NICKNAME_TAKEN se è di un altro giocatore o riservato
     */
    public PlayerResponseDto changeNickname(Long playerId, String nickName);
}
