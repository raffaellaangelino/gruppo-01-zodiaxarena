package com.l9_anagrams.service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.MatchResponseDto;
import com.l9_anagrams.dto.MatchResponseDto.MatchPlayerDto;
import com.l9_anagrams.dto.mission.MatchRewardsDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.MatchStatus;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

import tools.jackson.databind.json.JsonMapper;

@Service
public class MatchService {
	private static final JsonMapper PAYLOAD_MAPPER = JsonMapper.builder().build();

	private final MatchRepo matchRepo;
	private final ChallengeRepo challengeRepo;
	private final PlayerRepo playerRepo;
	private final MissionService missionService;

	public MatchService(MatchRepo matchRepo, ChallengeRepo challengeRepo, PlayerRepo playerRepo,
			MissionService missionService) {
		this.matchRepo = matchRepo;
		this.challengeRepo = challengeRepo;
		this.playerRepo = playerRepo;
		this.missionService = missionService;
	}

	@Transactional(readOnly = true)
	public MatchResponseDto get(Long userId, Long matchId) {
		Player viewer = currentPlayer(userId);
		Match match = readyMatch(matchId, viewer);

		Map<String, MatchPlayerDto> players = new LinkedHashMap<>();
		players.put("A", new MatchPlayerDto(match.getChallenger().getId(), match.getChallenger().getNickName(),
				match.getChallengerDeckSnapshot().getGod()));
		players.put("B", new MatchPlayerDto(match.getChallenged().getId(), match.getChallenged().getNickName(),
				match.getChallengedDeckSnapshot().getGod()));

		MatchRewardsDto rewards = missionService.rewardsFor(viewer.getId(), match.getId());
		return new MatchResponseDto(
				match.getId(),
				isChallenger(match, viewer) ? "A" : "B",
				match.getCompletedAt(),
				players,
				PAYLOAD_MAPPER.readTree(match.getEnginePayload()),
				rewards);
	}

	/**
	 * Il giocatore ha aperto il Rotolo: la partita esce da "Da giocare" / "Ti aspettano".
	 * La prima volta fa avanzare le missioni WATCH_REPLAYS; le volte successive non cambia nulla.
	 */
	@Transactional
	public void markSeen(Long userId, Long matchId) {
		Player viewer = currentPlayer(userId);
		Match match = readyMatch(matchId, viewer);
		Challenge challenge = match.getChallenge();
		LocalDateTime now = LocalDateTime.now();
		boolean firstTime;
		if (isChallenger(match, viewer)) {
			firstTime = challenge.getChallengerReadAt() == null;
			if (firstTime) {
				challenge.setChallengerReadAt(now);
			}
		} else {
			firstTime = challenge.getChallengedReadAt() == null;
			if (firstTime) {
				challenge.setChallengedReadAt(now);
			}
		}
		challengeRepo.save(challenge);
		if (firstTime) {
			missionService.onReplaySeen(viewer.getId());
		}
	}

	private Match readyMatch(Long matchId, Player viewer) {
		return matchRepo.findByIdAndParticipant(matchId, viewer.getId())
				.filter(match -> match.getStatus() == MatchStatus.READY && match.getEnginePayload() != null)
				.orElseThrow(() -> new ResourceNotFoundException("Partita non trovata"));
	}

	private static boolean isChallenger(Match match, Player viewer) {
		return match.getChallenger().getId().equals(viewer.getId());
	}

	private Player currentPlayer(Long userId) {
		return playerRepo.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
	}
}
