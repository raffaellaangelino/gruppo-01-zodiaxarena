package com.l9_anagrams.service;

import com.l9_anagrams.dto.FriendListDto;
import com.l9_anagrams.dto.FriendRequestCreatedDto;
import com.l9_anagrams.dto.FriendRequestListDto;

public interface FriendshipService {

    FriendRequestCreatedDto create(Long appUserId, Long addresseeId);

    FriendListDto listFriends(Long appUserId);

    void removeFriend(Long appUserId, Long playerId);

    void accept(Long appUserId, Long friendshipId);

    void decline(Long appUserId, Long friendshipId);

    void withdraw(Long appUserId, Long friendshipId);

    FriendRequestListDto listRequests(Long appUserId, String box);
}
