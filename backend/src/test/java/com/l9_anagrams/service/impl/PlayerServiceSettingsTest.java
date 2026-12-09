package com.l9_anagrams.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.PlayerSettingsDto;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;
import com.l9_anagrams.service.NotificationService;

class PlayerServiceSettingsTest {

	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final PlayerServiceImpl service = new PlayerServiceImpl(playerRepo, mock(ChallengeRepo.class),
			mock(TradeRepo.class), mock(MatchRepo.class), mock(NotificationService.class));
	private final Player lyra = new Player();
	private final Player orion = new Player();

	@BeforeEach
	void setUp() {
		lyra.setId(7L);
		orion.setId(8L);
		when(playerRepo.findById(7L)).thenReturn(Optional.of(lyra));
		when(playerRepo.findById(8L)).thenReturn(Optional.of(orion));
	}

	@Test
	void replayNotesAreOnByDefault() {
		assertTrue(new Player().isReplayNotes());
		assertEquals(new PlayerSettingsDto(true), service.getSettings(7L));
	}

	@Test
	void updateSavesAndReturnsTheSettings() {
		assertEquals(new PlayerSettingsDto(false), service.updateSettings(7L, new PlayerSettingsDto(false)));

		assertFalse(lyra.isReplayNotes());
		assertEquals(new PlayerSettingsDto(false), service.getSettings(7L));
	}

	@Test
	void settingsBelongToTheCallerOnly() {
		service.updateSettings(7L, new PlayerSettingsDto(false));

		assertTrue(orion.isReplayNotes());
		assertEquals(new PlayerSettingsDto(true), service.getSettings(8L));
	}

	@Test
	void unknownPlayerIsNotFound() {
		assertThrows(ResourceNotFoundException.class, () -> service.getSettings(99L));
	}
}
