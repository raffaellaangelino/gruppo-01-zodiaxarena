package com.l9_anagrams.repo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.PlanetTier;

import jakarta.persistence.LockModeType;

public interface PlayerCardRepo extends JpaRepository<PlayerCard, Long> {

    @EntityGraph(attributePaths = { "cardDefinition", "cardDefinition.sign", "cardDefinition.planet" })
    List<PlayerCard> findByPlayerId(Long playerId);

    @EntityGraph(attributePaths = { "cardDefinition", "cardDefinition.sign", "cardDefinition.planet" })
    Optional<PlayerCard> findByIdAndPlayerId(Long id, Long PlayerId);

    @EntityGraph(attributePaths = { "cardDefinition", "cardDefinition.sign", "cardDefinition.planet" })
    List<PlayerCard> findByIdInAndPlayerId(Collection<Long> ids, Long playerId);

    long countByPlayerId(Long playerId);

    boolean existsByPlayerIdAndCardDefinitionId(Long playerId, Long cardDefinitionId);

    /** Id del catalogo delle carte possedute: i doppioni contano una volta. */
    @Query("select distinct pc.cardDefinition.id from PlayerCard pc where pc.player.id = :playerId")
    List<Long> findOwnedCardDefinitionIds(@Param("playerId") Long playerID);

    /** Come {@link #findOwnedCardDefinitionIds}, solo per i pianeti di quella tier. Non usato al momento. */
    @Query("select distinct pc.cardDefinition.id from PlayerCard pc "
            + "where pc.player.id = :playerId and pc.cardDefinition.planet.tier = :tier")
    List<Long> findOwnedCardDefinitionIdsByTier(
            @Param("playerId") Long playerId,
            @Param("tier") PlanetTier tier);

    /** Come {@link #findOwnedCardDefinitionIds}, solo per un tipo di carta: serve al completamento della collezione. */
    @Query("select distinct pc.cardDefinition.id from PlayerCard pc "
            + "where pc.player.id = :playerId and pc.cardDefinition.type = :type")
    List<Long> findOwnedCardDefinitionIdsByType(@Param("playerId") Long playerId, @Param("type") CardType type);

    /**
     * Le copie bloccate in scrittura, in ordine di id.
     *
     * <p>
     * L'ordine fisso evita deadlock tra transazioni che bloccano le stesse copie, come due scambi.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select pc from PlayerCard pc where pc.id in :ids order by pc.id")
    List<PlayerCard> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    /**
     * Segna come viste le copie del giocatore di queste carte del catalogo ({@code POST /api/collection/seen}).
     *
     * <p>
     * Tocca solo le copie sue. Rieseguita non cambia nulla.
     *
     * @return quante copie erano ancora nuove
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PlayerCard pc set pc.unseen = false "
            + "where pc.player.id = :playerId and pc.cardDefinition.id in :cardIds and pc.unseen = true")
    int markSeen(@Param("playerId") Long playerId, @Param("cardIds") Collection<Long> cardIds);

    /** Coppie (pianeta, segno) delle carte possedute, di qualsiasi Casa: servono al mazzo natale. */
    @Query("select distinct new com.l9_anagrams.repo.OwnedPlanetSign(p.id, s.id) from PlayerCard pc "
            + "join pc.cardDefinition cd left join cd.planet p join cd.sign s where pc.player.id = :playerId")
    List<OwnedPlanetSign> findOwnedPlanetSigns(@Param("playerId") Long playerId);

}
