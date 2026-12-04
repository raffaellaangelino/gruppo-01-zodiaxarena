package com.l9_anagrams.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;
import com.l9_anagrams.service.NotificationService;

class PlayerServiceNicknameTest {

	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final NotificationService notificationService = mock(NotificationService.class);
	private final PlayerServiceImpl service = new PlayerServiceImpl(playerRepo, challengeRepo,
			mock(TradeRepo.class), mock(MatchRepo.class), notificationService);
	private Player player;

	@BeforeEach
	void setUp() {
		AppUser user = new AppUser();
		user.setId(7L);
		player = new Player(user, "Lyra");
		player.setId(7L);
		when(playerRepo.findByAppUserId(7L)).thenReturn(Optional.of(player));
	}

	@Test
	void changeNicknameSavesItAsWrittenAndReturnsTheProfile() {
		when(playerRepo.existsByNickNameIgnoreCaseAndIdNot("Orion_7", 7L)).thenReturn(false);
		when(challengeRepo.countToPlay(7L)).thenReturn(2L);

		PlayerResponseDto dto = service.changeNickname(7L, " Orion_7 ");

		assertEquals("Orion_7", player.getNickName());
		assertEquals("Orion_7", dto.nickName());
		assertEquals(2L, dto.pending().challenges());
		verify(playerRepo).saveAndFlush(player);
	}

	@Test
	void changingOnlyTheCaseOfOwnNicknameIsAllowed() {
		when(playerRepo.existsByNickNameIgnoreCaseAndIdNot("LYRA", 7L)).thenReturn(false);

		service.changeNickname(7L, "LYRA");

		assertEquals("LYRA", player.getNickName());
	}

	@Test
	void nicknameOfAnotherPlayerIs409NicknameTaken() {
		when(playerRepo.existsByNickNameIgnoreCaseAndIdNot("Maia", 7L)).thenReturn(true);

		ConflictException e = assertThrows(ConflictException.class, () -> service.changeNickname(7L, "Maia"));

		assertEquals(ApiErrorCode.NICKNAME_TAKEN, e.getCode());
		assertEquals("Lyra", player.getNickName());
		verify(playerRepo, never()).saveAndFlush(player);
	}

	@Test
	void raceOnUniqueIndexIs409NicknameTaken() {
		when(playerRepo.saveAndFlush(player)).thenThrow(new DataIntegrityViolationException("duplicate"));

		ConflictException e = assertThrows(ConflictException.class, () -> service.changeNickname(7L, "Maia"));

		assertEquals(ApiErrorCode.NICKNAME_TAKEN, e.getCode());
	}
}
