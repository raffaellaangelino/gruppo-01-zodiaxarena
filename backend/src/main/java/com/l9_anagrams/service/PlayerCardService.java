package com.l9_anagrams.service;

import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.dto.CollectionProgressDto;
import com.l9_anagrams.dto.CollectionResponseDto;
import com.l9_anagrams.dto.CollectionSeenRequestDto;
import com.l9_anagrams.dto.RecycleRequestDto;
import com.l9_anagrams.dto.RecycleResponseDto;
import com.l9_anagrams.entity.CardDefinition;

public interface PlayerCardService {

    public CollectionResponseDto getCollection(Long appUserId);

    /** Progressi della collezione (§4.2, §10.3): creature e Ascendenti diversi posseduti sul totale. */
    public CollectionProgressDto progress(Long playerId);

    /**
     * Ricicla doppioni in cambio di crediti (Contratto API §4.4).
     * Mai l'ultima copia di una carta, mai una copia in un Cielo: altrimenti 422 CANNOT_RECYCLE_LAST_COPY.
     */
    public RecycleResponseDto recycle(Long appUserId, RecycleRequestDto request);

    /**
     * Segna come viste le carte indicate (Contratto API §4.2): GET /api/collection non le mostra più
     * con isNew. Idempotente; id ripetuti contano una volta; id sconosciuti o di carte che il giocatore
     * non possiede si ignorano. Le copie degli altri giocatori non cambiano.
     */
    public void markSeen(Long appUserId, CollectionSeenRequestDto request);

    /**
     * Le copie di una carta del giocatore (§4.3), con le stesse regole del riciclo: mai l'ultima copia,
     * mai una copia in un Cielo. Carta non posseduta: quantità 0.
     */
    public CardDetailDto.Owned ownership(Long playerId, CardDefinition card);
}
