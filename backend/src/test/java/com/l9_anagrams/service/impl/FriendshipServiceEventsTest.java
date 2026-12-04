package com.l9_anagrams.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.FriendRemovedEventDto;
import com.l9_anagrams.dto.FriendRequestEventDto;
import com.l9_anagrams.entity.Friendship;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.FriendshipStatus;
import com.l9_anagrams.repo.FriendshipRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.service.NotificationService;
import com.l9_anagrams.service.NotificationSseRegistry;

/** Eventi SSE delle amicizie (B20): nomi nuovi insieme ai vecchi, FRIEND_REMOVED, tutti dopo il commit. */
class FriendshipServiceEventsTest {

	private static final long ME_USER = 50L;
	private static final long ME = 5L;
	private static final long FRIEND = 2L;
	private static final long FRIENDSHIP_ID = 30L;

	private final FriendshipRepo friendshipRepo = mock(FriendshipRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final FriendshipServiceImpl service = new FriendshipServiceImpl(friendshipRepo, playerRepo, sseRegistry,
			mock(NotificationService.class));

	private final Player me = player(ME);
	private final Player friend = player(FRIEND);

	@BeforeEach
	void setUp() {
		when(playerRepo.findByAppUserId(ME_USER)).thenReturn(Optional.of(me));
	}

	@Test
	void removingAFriendSendsFriendRemovedToTheOtherPlayer() {
		Friendship friendship = friendship(friend, FriendshipStatus.ACCEPTED);
		when(friendshipRepo.findByPlayerLowIdAndPlayerHighIdAndStatus(FRIEND, ME, FriendshipStatus.ACCEPTED))
				.thenReturn(Optional.of(friendship));

		service.removeFriend(ME_USER, FRIEND);

		verify(friendshipRepo).delete(friendship);
		verify(sseRegistry).sendAfterCommit(FRIEND, "FRIEND_REMOVED", new FriendRemovedEventDto(ME));
		verify(sseRegistry, never()).send(anyLong(), anyString(), any());
	}

	@Test
	void acceptingSendsTheNewAndTheLegacyEventName() {
		when(friendshipRepo.findById(FRIENDSHIP_ID)).thenReturn(Optional.of(friendship(friend, FriendshipStatus.PENDING)));

		service.accept(ME_USER, FRIENDSHIP_ID);

		FriendRequestEventDto event = new FriendRequestEventDto(FRIENDSHIP_ID, "ACCEPTED");
		verify(sseRegistry).sendAfterCommit(FRIEND, "FRIEND_REQUEST_ACCEPTED", event);
		verify(sseRegistry).sendAfterCommit(FRIEND, "friend-request-accepted", event);
		verify(sseRegistry, never()).send(anyLong(), anyString(), any());
	}

	@Test
	void withdrawingSendsTheNewAndTheLegacyEventName() {
		when(friendshipRepo.findByIdAndRequesterId(FRIENDSHIP_ID, ME))
				.thenReturn(Optional.of(friendship(me, FriendshipStatus.PENDING)));

		service.withdraw(ME_USER, FRIENDSHIP_ID);

		FriendRequestEventDto event = new FriendRequestEventDto(FRIENDSHIP_ID, "WITHDRAWN");
		verify(sseRegistry).sendAfterCommit(eq(FRIEND), eq("FRIEND_REQUEST_WITHDRAWN"), eq(event));
		verify(sseRegistry).sendAfterCommit(eq(FRIEND), eq("friend-request-withdrawn"), eq(event));
	}

	/** Amicizia tra me e l'amico (low = FRIEND, high = ME), chiesta da requester. */
	private Friendship friendship(Player requester, FriendshipStatus status) {
		Friendship friendship = new Friendship();
		friendship.setId(FRIENDSHIP_ID);
		friendship.setPlayerLow(friend);
		friendship.setPlayerHigh(me);
		friendship.setRequester(requester);
		friendship.setStatus(status);
		return friendship;
	}

	private static Player player(long id) {
		Player player = new Player();
		player.setId(id);
		return player;
	}
}
