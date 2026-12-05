package com.l9_anagrams.service;

import com.l9_anagrams.dto.DeckValidationDto;
import com.l9_anagrams.dto.deck.DeckListResponse;
import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.dto.deck.DeckCandidatesResponse;
import com.l9_anagrams.dto.deck.DeckSaveRequest;
import com.l9_anagrams.dto.deck.DeckValidateResponse;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.Player;

public interface DeckService {

    int MAX_DECKS = 3;

    DeckListResponse listDecks(String email);

    DeckResponse getDeck(String email, Long deckId);

    DeckResponse createDeck(String email, DeckSaveRequest request);

    DeckResponse updateDeck(String email, Long deckId, DeckSaveRequest request);

    void deleteDeck(String email, Long deckId);

    /** Esito ufficiale di un Cielo non salvato (§5.4): non crea e non modifica mazzi. */
    DeckValidateResponse validateDraft(String email, DeckSaveRequest request);

    /** Carte per uno slot di un Cielo, con l'anteprima delle conseguenze (§5.3). */
    DeckCandidatesResponse candidates(String email, Long deckId, DeckSlot slot, boolean includeMissing);

    /**
     * Regole di gioco (V2, V3, V4, V8) su un mazzo già salvato, decise dall'engine;
     * la usano le sfide (ChallengeDeckService). V1 (Dio) la controlla chi chiama.
     */
    DeckValidationDto validateDeck(Player player, Deck deck);
}
