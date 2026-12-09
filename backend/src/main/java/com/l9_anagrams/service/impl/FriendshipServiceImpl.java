package com.l9_anagrams.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.FriendListDto;
import com.l9_anagrams.dto.FriendRemovedEventDto;
import com.l9_anagrams.dto.FriendRequestCreatedDto;
import com.l9_anagrams.dto.FriendRequestEventDto;
import com.l9_anagrams.dto.FriendRequestItemDto;
import com.l9_anagrams.dto.FriendRequestListDto;
import com.l9_anagrams.dto.FriendResponseDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.entity.Friendship;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.FriendshipStatus;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.FriendshipRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.service.FriendshipService;
import com.l9_anagrams.service.NotificationService;
import com.l9_anagrams.service.NotificationSseRegistry;

/** Implementa {@link FriendshipService}. */
@Service
public class FriendshipServiceImpl implements FriendshipService {

    // Nomi degli eventi SSE (§13.3, §19.7), uniformi a quelli di sfide e scambi
    static final String EVENT_REQUEST_RECEIVED = "FRIEND_REQUEST_RECEIVED";
    static final String EVENT_REQUEST_ACCEPTED = "FRIEND_REQUEST_ACCEPTED";
    static final String EVENT_REQUEST_DECLINED = "FRIEND_REQUEST_DECLINED";
    static final String EVENT_REQUEST_WITHDRAWN = "FRIEND_REQUEST_WITHDRAWN";
    static final String EVENT_FRIEND_REMOVED = "FRIEND_REMOVED";
    // Nomi vecchi, mandati insieme ai nuovi durante il passaggio: da togliere quando il frontend usa i nuovi
    static final String LEGACY_REQUEST_RECEIVED = "friend-request-received";
    static final String LEGACY_REQUEST_ACCEPTED = "friend-request-accepted";
    static final String LEGACY_REQUEST_DECLINED = "friend-request-declined";
    static final String LEGACY_REQUEST_WITHDRAWN = "friend-request-withdrawn";

    private final FriendshipRepo friendshipRepo;
    private final PlayerRepo playerRepo;
    private final NotificationSseRegistry sseRegistry;
    private final NotificationService notificationService;

    public FriendshipServiceImpl(
            FriendshipRepo friendshipRepo,
            PlayerRepo playerRepo,
            NotificationSseRegistry sseRegistry,
            NotificationService notificationService) {
        this.friendshipRepo = friendshipRepo;
        this.playerRepo = playerRepo;
        this.sseRegistry = sseRegistry;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public FriendRequestCreatedDto create(Long appUserId, Long addresseeId) {
        Player requester = currentPlayer(appUserId);

        if (requester.getId().equals(addresseeId)) {
            throw new ConflictException(ApiErrorCode.CANNOT_FRIEND_SELF,
                    "A player cannot send a friend request to themselves");
        }

        Player addressee = playerRepo.findById(addresseeId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found"));

        lockPlayers(requester.getId(), addressee.getId());

        Long lowId = Math.min(requester.getId(), addressee.getId());
        Long highId = Math.max(requester.getId(), addressee.getId());

        if (friendshipRepo.existsByPlayerLowIdAndPlayerHighId(lowId, highId)) {
            throw new ConflictException(ApiErrorCode.FRIENDSHIP_ALREADY_EXISTS,
                    "A friendship or pending friend request already exists");
        }

        Player playerLow = requester.getId().equals(lowId) ? requester : addressee;
        Player playerHigh = requester.getId().equals(lowId) ? addressee : requester;
        LocalDateTime now = LocalDateTime.now();

        Friendship friendship = new Friendship();
        friendship.setPlayerLow(playerLow);
        friendship.setPlayerHigh(playerHigh);
        friendship.setRequester(requester);
        friendship.setStatus(FriendshipStatus.PENDING);
        friendship.setCreatedAt(now);
        friendship.setAcceptedAt(null);

        Friendship saved = friendshipRepo.save(friendship);

        sendFriendEvent(addressee.getId(), EVENT_REQUEST_RECEIVED, LEGACY_REQUEST_RECEIVED,
                new FriendRequestEventDto(saved.getId(), FriendshipStatus.PENDING.name()));
        notificationService.notify(addressee, NotificationType.FRIEND_REQUEST_RECEIVED, requester,
                NotificationRefDto.friendship(saved.getId()));

        return new FriendRequestCreatedDto(saved.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public FriendListDto listFriends(Long appUserId) {
        Player player = currentPlayer(appUserId);

        List<FriendResponseDto> friends = friendshipRepo
                .findByPlayerAndStatus(player.getId(), FriendshipStatus.ACCEPTED)
                .stream()
                .map(friendship -> {
                    Player friend = friendship.getPlayerLow().getId().equals(player.getId())
                            ? friendship.getPlayerHigh()
                            : friendship.getPlayerLow();
                    return FriendResponseDto.from(friend, friendship.getAcceptedAt());
                })
                .toList();

        return new FriendListDto(friends);
    }

    @Override
    @Transactional
    public void removeFriend(Long appUserId, Long playerId) {
        Player player = currentPlayer(appUserId);

        if (player.getId().equals(playerId)) {
            throw new ConflictException(ApiErrorCode.CANNOT_FRIEND_SELF,
                    "A player cannot be friends with themselves");
        }

        long lowId = Math.min(player.getId(), playerId);
        long highId = Math.max(player.getId(), playerId);

        Friendship friendship = friendshipRepo
                .findByPlayerLowIdAndPlayerHighIdAndStatus(lowId, highId, FriendshipStatus.ACCEPTED)
                .orElseThrow(() -> new ResourceNotFoundException("Friendship not found"));

        friendshipRepo.delete(friendship);

        // L'altro giocatore toglie l'amico dalla lista; playerId è chi lo ha rimosso
        sseRegistry.sendAfterCommit(playerId, EVENT_FRIEND_REMOVED, new FriendRemovedEventDto(player.getId()));
    }

    @Override
    @Transactional
    public void accept(Long appUserId, Long friendshipId) {
        Player addressee = currentPlayer(appUserId);
        Friendship friendship = friendshipRepo.findById(friendshipId)
                .orElseThrow(() -> new ResourceNotFoundException("Friend request not found"));

        if (!isAddressee(friendship, addressee.getId())) {
            throw new ResourceNotFoundException("Friend request not found");
        }

        requirePending(friendship);
        friendship.setStatus(FriendshipStatus.ACCEPTED);
        friendship.setAcceptedAt(LocalDateTime.now());
        friendshipRepo.save(friendship);

        sendFriendEvent(friendship.getRequester().getId(), EVENT_REQUEST_ACCEPTED, LEGACY_REQUEST_ACCEPTED,
                new FriendRequestEventDto(friendship.getId(), FriendshipStatus.ACCEPTED.name()));
        notificationService.notify(friendship.getRequester(), NotificationType.FRIEND_REQUEST_ACCEPTED, addressee,
                NotificationRefDto.friendship(friendship.getId()));
    }

    @Override
    @Transactional
    public void decline(Long appUserId, Long friendshipId) {
        Player addressee = currentPlayer(appUserId);
        Friendship friendship = friendshipRepo.findById(friendshipId)
                .orElseThrow(() -> new ResourceNotFoundException("Friend request not found"));

        if (!isAddressee(friendship, addressee.getId())) {
            throw new ResourceNotFoundException("Friend request not found");
        }

        requirePending(friendship);
        Long requesterId = friendship.getRequester().getId();
        Long deletedFriendshipId = friendship.getId();
        friendshipRepo.delete(friendship);

        sendFriendEvent(requesterId, EVENT_REQUEST_DECLINED, LEGACY_REQUEST_DECLINED,
                new FriendRequestEventDto(deletedFriendshipId, "DECLINED"));
    }

    @Override
    @Transactional
    public void withdraw(Long appUserId, Long friendshipId) {
        Player requester = currentPlayer(appUserId);
        Friendship friendship = friendshipRepo.findByIdAndRequesterId(friendshipId, requester.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Friend request not found"));

        requirePending(friendship);
        Long addresseeId = friendship.getRequester().getId().equals(friendship.getPlayerLow().getId())
                ? friendship.getPlayerHigh().getId()
                : friendship.getPlayerLow().getId();
        Long deletedFriendshipId = friendship.getId();
        friendshipRepo.delete(friendship);

        sendFriendEvent(addresseeId, EVENT_REQUEST_WITHDRAWN, LEGACY_REQUEST_WITHDRAWN,
                new FriendRequestEventDto(deletedFriendshipId, "WITHDRAWN"));
    }

    @Override
    @Transactional(readOnly = true)
    public FriendRequestListDto listRequests(Long appUserId, String box) {
        Player player = currentPlayer(appUserId);

        if ("SENT".equalsIgnoreCase(box)) {
            List<FriendRequestItemDto> requests = friendshipRepo
                    .findSentRequests(player.getId(), FriendshipStatus.PENDING)
                    .stream()
                    .map(friendship -> FriendRequestItemDto.from(friendship, "SENT"))
                    .toList();
            return new FriendRequestListDto(requests);
        }

        if ("RECEIVED".equalsIgnoreCase(box)) {
            List<FriendRequestItemDto> requests = friendshipRepo
                    .findReceivedRequests(player.getId(), FriendshipStatus.PENDING)
                    .stream()
                    .map(friendship -> FriendRequestItemDto.from(friendship, "RECEIVED"))
                    .toList();
            return new FriendRequestListDto(requests);
        }

        throw new IllegalArgumentException("box must be SENT or RECEIVED");
    }

    /**
     * Evento d'amicizia dopo il commit, con il nome nuovo (B20) e, finché il frontend non è
     * aggiornato, anche con quello vecchio in kebab-case: un nome sconosciuto il frontend lo ignora.
     */
    private void sendFriendEvent(Long playerId, String eventName, String legacyName, Object payload) {
        sseRegistry.sendAfterCommit(playerId, eventName, payload);
        sseRegistry.sendAfterCommit(playerId, legacyName, payload);
    }

    private Player currentPlayer(Long appUserId) {
        return playerRepo.findByAppUserId(appUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
    }

    private void lockPlayers(Long firstId, Long secondId) {
        long first = Math.min(firstId, secondId);
        long second = Math.max(firstId, secondId);
        playerRepo.findByForUpdate(first);
        playerRepo.findByForUpdate(second);
    }

    /** Il destinatario è il giocatore della coppia che non ha mandato la richiesta. */
    private boolean isAddressee(Friendship friendship, Long playerId) {
        if (friendship.getRequester().getId().equals(friendship.getPlayerLow().getId())) {
            return friendship.getPlayerHigh().getId().equals(playerId);
        }
        return friendship.getPlayerLow().getId().equals(playerId);
    }

    private void requirePending(Friendship friendship) {
        if (friendship.getStatus() != FriendshipStatus.PENDING) {
            throw new ConflictException(ApiErrorCode.FRIEND_REQUEST_NOT_PENDING,
                    "The friend request is not pending");
        }
    }
}
