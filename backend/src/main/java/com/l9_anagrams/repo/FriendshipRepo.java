package com.l9_anagrams.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Friendship;
import com.l9_anagrams.enums.FriendshipStatus;

public interface FriendshipRepo extends JpaRepository<Friendship, Long> {

    Optional<Friendship> findByPlayerLowIdAndPlayerHighId(Long playerLowId, Long playerHighId);

    boolean existsByPlayerLowIdAndPlayerHighId(Long playerLowId, Long playerHighId);

    @EntityGraph(attributePaths = { "playerLow", "playerHigh", "requester", "playerLow.sunSign", "playerHigh.sunSign" })
    Optional<Friendship> findByIdAndRequesterId(Long id, Long requesterId);

    @EntityGraph(attributePaths = { "playerLow", "playerHigh", "requester", "playerLow.sunSign", "playerHigh.sunSign" })
    @Override
    Optional<Friendship> findById(Long id);

    @EntityGraph(attributePaths = { "playerLow", "playerHigh", "requester", "playerLow.sunSign", "playerHigh.sunSign" })
    @Query("select f from Friendship f "
            + "where f.status = :status and (f.playerLow.id = :playerId or f.playerHigh.id = :playerId) "
            + "order by f.acceptedAt desc")
    List<Friendship> findByPlayerAndStatus(
            @Param("playerId") Long playerId,
            @Param("status") FriendshipStatus status);

    @EntityGraph(attributePaths = { "playerLow", "playerHigh", "requester", "playerLow.sunSign", "playerHigh.sunSign" })
    @Query("select f from Friendship f "
            + "where f.requester.id = :requesterId and f.status = :status "
            + "order by f.createdAt desc")
    List<Friendship> findSentRequests(
            @Param("requesterId") Long requesterId,
            @Param("status") FriendshipStatus status);

    @EntityGraph(attributePaths = { "playerLow", "playerHigh", "requester", "playerLow.sunSign", "playerHigh.sunSign" })
    @Query("select f from Friendship f "
            + "where f.requester.id <> :playerId "
            + "and f.status = :status "
            + "and (f.playerLow.id = :playerId or f.playerHigh.id = :playerId) "
            + "order by f.createdAt desc")
    List<Friendship> findReceivedRequests(
            @Param("playerId") Long playerId,
            @Param("status") FriendshipStatus status);

    Optional<Friendship> findByPlayerLowIdAndPlayerHighIdAndStatus(
            Long playerLowId,
            Long playerHighId,
            FriendshipStatus status);
}
