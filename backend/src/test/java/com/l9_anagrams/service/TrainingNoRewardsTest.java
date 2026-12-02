package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.JSON;
import static com.l9_anagrams.service.RewardTestData.player;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.mapper.ChallengeEngineMapper;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PlanetRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.SignRepo;

/**
 * L'allenamento contro Ermes non dà crediti e non fa avanzare le missioni: non crea Match
 * e TrainingService non dipende da ChallengeRewardService né da MissionService.
 */
class TrainingNoRewardsTest {

	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final PlanetRepo planetRepo = mock(PlanetRepo.class);
	private final SignRepo signRepo = mock(SignRepo.class);
	private final ChallengeDeckService deckService = mock(ChallengeDeckService.class);
	private final EngineClient engineClient = mock(EngineClient.class);
	private final ChallengeEngineMapper engineMapper = mock(ChallengeEngineMapper.class);

	private final TrainingService training = new TrainingService(playerRepo, cardDefinitionRepo, planetRepo, signRepo,
			deckService, engineClient, engineMapper);

	@Test
	void trainingGivesNoCreditsAndNoMissionProgress() {
		Player player = player(1L);
		Planet planet = new Planet();
		planet.setId(1L);
		Sign sign = new Sign("Bilancia", SignType.AIR, 10, 10);
		sign.setId(1L);
		when(playerRepo.findByAppUserEmail("p1@test.it")).thenReturn(Optional.of(player));
		when(deckService.snapshotOwnedDeck(player, 5L)).thenReturn(new ChallengeDeckSnapshot());
		when(planetRepo.findByName(anyString())).thenReturn(Optional.of(planet));
		when(signRepo.findByName(anyString())).thenReturn(Optional.of(sign));
		when(cardDefinitionRepo.findByPlanetIdAndSignId(anyLong(), anyLong())).thenReturn(Optional.of(new CardDefinition()));
		when(cardDefinitionRepo.findBySignIdAndPlanetIsNull(anyLong())).thenReturn(Optional.of(new CardDefinition()));
		when(engineClient.playMatch(any(), any(), any()))
				.thenReturn(JSON.readTree("{\"outcome\": \"PLAYER_A_WINS\", \"reason\": \"KO\", \"log\": []}"));

		training.play("p1@test.it", 5L);

		verify(playerRepo, never()).findByForUpdate(anyLong());
		verify(playerRepo, never()).addCredits(anyLong(), anyLong());
	}
}
