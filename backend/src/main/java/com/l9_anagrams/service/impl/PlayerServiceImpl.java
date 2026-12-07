package com.l9_anagrams.service.impl;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.dto.PlayerSettingsDto;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;
import com.l9_anagrams.service.NotificationService;
import com.l9_anagrams.service.PlayerService;
import com.l9_anagrams.service.ReservedNicknames;

/** Implementa {@link PlayerService}. */
@Service
public class PlayerServiceImpl implements PlayerService {

	private final PlayerRepo playerRepo;
	private final ChallengeRepo challengeRepo;
	private final TradeRepo tradeRepo;
	private final MatchRepo matchRepo;
	private final NotificationService notificationService;

	public PlayerServiceImpl(PlayerRepo playerRepo, ChallengeRepo challengeRepo, TradeRepo tradeRepo,
			MatchRepo matchRepo, NotificationService notificationService) {
		this.playerRepo = playerRepo;
		this.challengeRepo = challengeRepo;
		this.tradeRepo = tradeRepo;
		this.matchRepo = matchRepo;
		this.notificationService = notificationService;
	}

	@Override
	@Transactional(readOnly = true)
	public PlayerResponseDto getMe(Long playerId) {
		Player player = playerRepo.findByAppUserId(playerId)
				.orElseThrow(
						() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
		return withCounters(player);
	}

	/** Riepilogo con i contatori della barra: tutti del solo giocatore indicato. */
	private PlayerResponseDto withCounters(Player player) {
		Long id = player.getId();
		PlayerResponseDto.Pending pending = new PlayerResponseDto.Pending(
				challengeRepo.countToPlay(id),
				tradeRepo.countByRecipientIdAndStatus(id, TradeStatus.PENDING),
				matchRepo.countUnseenReady(id));
		return PlayerResponseDto.from(player, pending, notificationService.countUnread(id));
	}

	@Override
	@Transactional(readOnly = true)
	public PlayerSettingsDto getSettings(Long playerId) {
		Player player = playerRepo.findById(playerId)
				.orElseThrow(
						() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
		return new PlayerSettingsDto(player.isReplayNotes());
	}

	@Override
	@Transactional
	public PlayerSettingsDto updateSettings(Long playerId, PlayerSettingsDto settings) {
		Player player = playerRepo.findById(playerId)
				.orElseThrow(
						() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
		player.setReplayNotes(settings.replayNotes());
		return new PlayerSettingsDto(player.isReplayNotes());
	}

	@Override
	@Transactional
	public PlayerResponseDto changeNickname(Long playerId, String nickName) {
		// si salva come scritto ("Lyra"); l'unicità ignora le maiuscole, come alla registrazione
		String nick = nickName.trim();
		Player player = playerRepo.findByAppUserId(playerId)
				.orElseThrow(
						() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
		if (ReservedNicknames.isReserved(nick) || playerRepo.existsByNickNameIgnoreCaseAndIdNot(nick, player.getId())) {
			throw nicknameTaken();
		}
		player.setNickName(nick);
		try {
			playerRepo.saveAndFlush(player);
		} catch (DataIntegrityViolationException e) {
			throw nicknameTaken();
		}
		return withCounters(player);
	}

	private static ConflictException nicknameTaken() {
		return new ConflictException(ApiErrorCode.NICKNAME_TAKEN, "Nickname already in use");
	}
}