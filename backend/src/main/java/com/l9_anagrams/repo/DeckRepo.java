package com.l9_anagrams.repo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Deck;


public interface DeckRepo extends JpaRepository<Deck, Long> {

    @EntityGraph(attributePaths = { "ascendant", "ascendant.cardDefinition.sign", "playerCards", "playerCards.cardDefinition", "playerCards.cardDefinition.sign", "playerCards.cardDefinition.planet" })
    Optional<Deck> findById(Long id);

    @EntityGraph(attributePaths = { "ascendant", "ascendant.cardDefinition.sign", "playerCards", "playerCards.cardDefinition", "playerCards.cardDefinition.sign", "playerCards.cardDefinition.planet" })
    List<Deck> findByPlayerId(Long playerId);

    @EntityGraph(attributePaths = { "ascendant", "ascendant.cardDefinition.sign", "playerCards", "playerCards.cardDefinition", "playerCards.cardDefinition.sign", "playerCards.cardDefinition.planet" })
    Optional<Deck> findByIdAndPlayerId(Long id, Long PlayerId);

    long countByPlayerId(Long playerId);

    boolean existsByPlayerCardsId(Long playerCardId);

    /** Mazzi che contengono almeno una delle copie indicate. Non usato al momento. */
    @Query("select distinct d from Deck d join d.playerCards pc where pc.id in :playerCardIds")
    List<Deck> findContainAnyPlayerCard(@Param ("playerCardIds") Collection<Long> playerCardIds);
}
