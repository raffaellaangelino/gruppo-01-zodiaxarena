package com.l9_anagrams.service;

import com.l9_anagrams.dto.CollectionProgressDto;
import com.l9_anagrams.dto.CollectionResponseDto;
import com.l9_anagrams.dto.RecycleRequestDto;
import com.l9_anagrams.dto.RecycleResponseDto;

public interface PlayerCardService {

    public CollectionResponseDto getCollection(Long appUserId);

    /** Progressi della collezione (§4.2, §10.3): creature e Ascendenti diversi posseduti sul totale. */
    public CollectionProgressDto progress(Long playerId);

    /**
     * Ricicla doppioni in cambio di crediti (Contratto API §4.4).
     * Mai l'ultima copia di una carta, mai una copia in un Cielo: altrimenti 422 CANNOT_RECYCLE_LAST_COPY.
     */
    public RecycleResponseDto recycle(Long appUserId, RecycleRequestDto request);
}
