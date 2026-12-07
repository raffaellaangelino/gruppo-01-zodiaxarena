package com.l9_anagrams.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Player;

import jakarta.persistence.LockModeType;

public interface PlayerRepo extends JpaRepository<Player, Long> {

    @EntityGraph(attributePaths = { "sunSign" })
    Optional<Player> findByAppUserId(Long userId);

    @EntityGraph(attributePaths = { "sunSign" })
    Optional<Player> findByAppUserEmail(String email);

    Optional<Player> findByNickName(String nickName);

    @EntityGraph(attributePaths = { "sunSign" })
    Optional<Player> findByNickNameIgnoreCase(String nickName);

    boolean existsByNickName(String nickName);

    List<Player> findTop20ByNickNameContainingIgnoreCaseAndIdNotOrderByNickNameAsc(String text, Long excludedId);

    boolean existsByNickNameIgnoreCase(String nickName);

    boolean existsByNickNameIgnoreCaseAndIdNot(String nickName, Long excludedId);

    boolean existsByAppUserId(Long userId);

    /** Il giocatore bloccato in scrittura fino alla fine della transazione: serializza le operazioni sui suoi crediti e sulle sue carte. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Player p where p.id = :id")
    Optional<Player> findByForUpdate(@Param("id") Long id);

    /**
     * Scala i crediti solo se il saldo basta, in un solo UPDATE: niente saldi negativi e niente lettura prima.
     *
     * <p>
     * Il contesto di persistenza si svuota dopo l'update, così le letture successive vedono il saldo nuovo.
     *
     * @return {@code 1} se i crediti sono stati scalati, {@code 0} se il saldo non bastava
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Player p set p.credits = p.credits - :amount "
            + "where p.id = :id and p.credits >= :amount")
    int spendCredits(@Param("id") Long id, @Param("amount") long amount);

    /**
     * Accredita i crediti in un solo UPDATE: due premi contemporanei si sommano senza sovrascriversi.
     *
     * @return {@code 1} se il giocatore esiste
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Player p set p.credits = p.credits + :amount where p.id = :id")
    int addCredits(@Param("id") Long id, @Param("amount") long amount);

}
