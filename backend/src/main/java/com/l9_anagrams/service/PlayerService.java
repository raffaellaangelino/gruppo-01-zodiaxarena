package com.l9_anagrams.service;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.dto.PlayerSettingsDto;

public interface PlayerService {

    /** Riepilogo del giocatore autenticato (§3.1), con notifiche non lette e contatori pending. */
    public PlayerResponseDto getMe(Long playerId);

    /** Impostazioni del giocatore (contratto §14). */
    public PlayerSettingsDto getSettings(Long playerId);

    /** Sostituisce tutte le impostazioni e restituisce quelle salvate. */
    public PlayerSettingsDto updateSettings(Long playerId, PlayerSettingsDto settings);

    /** Nessun limite al numero di cambi; 409 NICKNAME_TAKEN se è di un altro giocatore. */
    public PlayerResponseDto changeNickname(Long playerId, String nickName);
}
