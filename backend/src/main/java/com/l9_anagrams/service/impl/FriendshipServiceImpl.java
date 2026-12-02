package com.l9_anagrams.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.FriendListDto;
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

@Service
public class FriendshipServiceImpl implements FriendshipService {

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

        sseRegistry.send(addressee.getId(), "friend-request-received",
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

        sseRegistry.send(friendship.getRequester().getId(), "friend-request-accepted",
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

        sseRegistry.send(requesterId, "friend-request-declined",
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

        sseRegistry.send(addresseeId, "friend-request-withdrawn",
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
