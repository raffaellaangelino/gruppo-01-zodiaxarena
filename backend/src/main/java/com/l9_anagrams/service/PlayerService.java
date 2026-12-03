package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.dto.PlayerSettingsDto;

public interface PlayerService {

    /** Solo admin: da proteggere nel controller */
    public List<PlayerResponseDto> getAll();

    public PlayerResponseDto getMe(String email);

    // ** Un utente può leggere solo il proprio giocatore */
    public PlayerResponseDto getById(Long id, String email);

    /** Impostazioni del giocatore (contratto §14). */
    public PlayerSettingsDto getSettings(Long playerId);

    /** Sostituisce tutte le impostazioni e restituisce quelle salvate. */
    public PlayerSettingsDto updateSettings(Long playerId, PlayerSettingsDto settings);

    /** Nessun limite al numero di cambi; 409 NICKNAME_TAKEN se è di un altro giocatore. */
    public PlayerResponseDto changeNickname(Long playerId, String nickName);
}
