package com.l9_anagrams.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.ChallengeCreatedDto;
import com.l9_anagrams.dto.ChallengeItemDto;
import com.l9_anagrams.dto.ChallengeListResponseDto;
import com.l9_anagrams.dto.ChallengeEventDto;
import com.l9_anagrams.dto.MatchCreatedDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.ChallengeCancelReason;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.MatchStatus;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.exception.EngineClientException;
import com.l9_anagrams.integration.engine.exception.EngineErrors;
import com.l9_anagrams.integration.engine.mapper.ChallengeEngineMapper;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

import tools.jackson.databind.JsonNode;

@Service
public class ChallengeService {
	private final ChallengeRepo challengeRepo;
	private final MatchRepo matchRepo;
	private final PlayerRepo playerRepo;
	private final ChallengeDeckService deckService;
	private final EngineClient engineClient;
	private final ChallengeEngineMapper engineMapper;
	private final NotificationSseRegistry sseRegistry;
	private final NotificationService notificationService;
	private final ChallengeRewardService rewardService;
	private final CreditTransactionRepo creditRepo;
	private final ExpirationService expirationService;

	public ChallengeService(
			ChallengeRepo challengeRepo,
			MatchRepo matchRepo,
			PlayerRepo playerRepo,
			ChallengeDeckService deckService,
			EngineClient engineClient,
			ChallengeEngineMapper engineMapper,
			NotificationSseRegistry sseRegistry,
			NotificationService notificationService,
			ChallengeRewardService rewardService,
			CreditTransactionRepo creditRepo,
			ExpirationService expirationService) {
		this.challengeRepo = challengeRepo;
		this.matchRepo = matchRepo;
		this.playerRepo = playerRepo;
		this.deckService = deckService;
		this.engineClient = engineClient;
		this.engineMapper = engineMapper;
		this.sseRegistry = sseRegistry;
		this.notificationService = notificationService;
		this.rewardService = rewardService;
		this.creditRepo = creditRepo;
		this.expirationService = expirationService;
	}

	@Transactional
	public ChallengeCreatedDto create(String email, Long opponentId, Long deckId) {
		Player challenger = currentPlayer(email);
		if (challenger.getId().equals(opponentId)) {
			throw new ConflictException(ApiErrorCode.CANNOT_CHALLENGE_SELF, "A player cannot challenge themselves");
		}
		Player challenged = playerRepo.findById(opponentId)
				.orElseThrow(() -> new ResourceNotFoundException("Avversario non trovato"));

		lockPlayers(challenger.getId(), challenged.getId());
		if (challengeRepo.existsByChallengerIdAndChallengedIdAndStatus(challenger.getId(), challenged.getId(), ChallengeStatus.PENDING)
				|| challengeRepo.existsByChallengedIdAndChallengerIdAndStatus(challenger.getId(), challenged.getId(), ChallengeStatus.PENDING)) {
			throw pendingConflict(challenger, challenged);
		}

		Challenge challenge = new Challenge();
		challenge.setChallenger(challenger);
		challenge.setChallenged(challenged);
		challenge.setStatus(ChallengeStatus.PENDING);
		challenge.setChallengerDeckSnapshot(deckService.snapshotOwnedDeck(challenger, deckId));
		LocalDateTime now = LocalDateTime.now();
		challenge.setCreatedAt(now);
		challenge.setUpdatedAt(now);
		challenge.setExpiresAt(ExpirationService.expiresAt(now));
		challengeRepo.save(challenge);

		sseRegistry.sendAfterCommit(challenged.getId(), "CHALLENGE_RECEIVED",
				new ChallengeEventDto(challenge.getId(), null, ChallengeStatus.PENDING.name()));
		notificationService.notify(challenged, NotificationType.CHALLENGE_RECEIVED, challenger,
				NotificationRefDto.challenge(challenge.getId()));
		return new ChallengeCreatedDto(challenge.getId());
	}

	private ConflictException pendingConflict(Player challenger, Player challenged) {
		Challenge existing = challengeRepo.findByChallengerIdAndStatus(challenger.getId(), ChallengeStatus.PENDING).stream()
				.filter(item -> item.getChallenged().getId().equals(challenged.getId()))
				.findFirst()
				.orElseGet(() -> challengeRepo.findByChallengerIdAndStatus(challenged.getId(), ChallengeStatus.PENDING).stream()
						.filter(item -> item.getChallenged().getId().equals(challenger.getId()))
						.findFirst()
						.orElse(null));
		String message = existing == null
				? "A challenge is already pending"
				: "A challenge is already pending (challengeId=" + existing.getId() + ")";
		return new ConflictException(ApiErrorCode.CHALLENGE_ALREADY_PENDING, message);
	}

	@Transactional(readOnly = true)
	public ChallengeListResponseDto list(String email, String box) {
		Player player = currentPlayer(email);
		List<Challenge> challenges;
		boolean received;
		if ("TO_PLAY".equalsIgnoreCase(box)) {
			received = true;
			challenges = challengeRepo.findByChallengedIdOrderByCreatedAtDesc(player.getId()).stream()
					.filter(challenge -> challenge.getStatus() == ChallengeStatus.PENDING
							|| (challenge.getStatus() == ChallengeStatus.PLAYED && challenge.getChallengedReadAt() == null))
					.toList();
		} else if ("SENT".equalsIgnoreCase(box)) {
			received = false;
			challenges = challengeRepo.findByChallengerIdOrderByCreatedAtDesc(player.getId());
		} else {
			throw new IllegalArgumentException("box must be TO_PLAY or SENT");
		}
		Set<Long> rewarded = rewardedMatchIds(player.getId(), challenges);
		List<ChallengeItemDto> items = challenges.stream()
				.map(challenge -> ChallengeItemDto.from(challenge,
						received ? challenge.getChallenger() : challenge.getChallenged(),
						received ? "RECEIVED" : "SENT",
						challenge.getMatch() != null && rewarded.contains(challenge.getMatch().getId())))
				.toList();
		return new ChallengeListResponseDto(items);
	}

	/** Le partite della lista premiate per chi guarda (una sola query). */
	private Set<Long> rewardedMatchIds(Long playerId, List<Challenge> challenges) {
		List<Long> matchIds = challenges.stream()
				.map(Challenge::getMatch)
				.filter(Objects::nonNull)
				.map(Match::getId)
				.toList();
		return matchIds.isEmpty() ? Set.of() : Set.copyOf(creditRepo.findRewardedMatchIds(playerId, matchIds));
	}

	@Transactional
	public MatchCreatedDto accept(Long userId, Long challengeId, Long deckId) {
		Player challenged = playerRepo.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
		// Prima la scadenza (transazione propria, resta salvata anche se qui si risponde 409), poi la
		// sfida letta con il blocco: vede l'ultimo stato salvato anche con REPEATABLE READ (MySQL),
		// e accept, rifiuto, ritiro e job non la cambiano insieme
		expirationService.expireChallenge(challengeId);
		Challenge challenge = challengeRepo.findByIdAndChallengedIdForUpdate(challengeId, challenged.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Sfida non trovata"));
		requirePending(challenge);

		Match match = challenge.getMatch();
		if (match == null) {
			match = new Match();
			match.setChallenge(challenge);
			match.setChallenger(challenge.getChallenger());
			match.setChallenged(challenged);
			match.setChallengerDeckSnapshot(challenge.getChallengerDeckSnapshot());
			match.setStatus(MatchStatus.PENDING);
			match.setCreatedAt(LocalDateTime.now());
		}

		match.setChallengedDeckSnapshot(deckService.snapshotOwnedDeck(challenged, deckId));
		match = matchRepo.save(match);

		// L'errore annulla la transazione: la sfida resta PENDING e si può riaccettare
		JsonNode result;
		try {
			result = engineClient.playMatch(
					engineMapper.toParticipant(challenge.getChallenger(), challenge.getChallengerDeckSnapshot()),
					engineMapper.toParticipant(challenged, match.getChallengedDeckSnapshot()),
					java.util.Optional.empty());
		} catch (EngineClientException exception) {
			notifyMatchFailed(challenge, match);
			throw EngineErrors.toApiException(exception);
		}

		MatchOutcome outcome;
		try {
			JsonNode outcomeNode = result.get("outcome");
			if (outcomeNode == null) {
				throw new IllegalArgumentException("Engine response has no outcome");
			}
			outcome = mapOutcome(outcomeNode.asString());
		} catch (RuntimeException exception) {
			notifyMatchFailed(challenge, match);
			throw EngineErrors.invalidResponse(exception.getMessage());
		}

		JsonNode seedNode = result.get("seed");
		if (seedNode != null && seedNode.isIntegralNumber()) {
			match.setEngineSeed(seedNode.longValue());
		}
		match.setEnginePayload(result.toString());
		match.setOutcome(outcome);
		match.setStatus(MatchStatus.READY);
		match.setCompletedAt(LocalDateTime.now());
		matchRepo.save(match);

		challenge.setStatus(ChallengeStatus.PLAYED);
		challenge.setUpdatedAt(LocalDateTime.now());
		challenge.setChallengedReadAt(null);
		challenge.setChallengerReadAt(null);
		challengeRepo.save(challenge);

		// Crediti e missioni, nella stessa transazione: se fallisce, la sfida resta PENDING
		Long challengerId = challenge.getChallenger().getId();
		rewardService.rewardMatch(match, result);

		sseRegistry.sendAfterCommit(challengerId, "MATCH_READY",
				new ChallengeEventDto(challenge.getId(), match.getId(), MatchStatus.READY.name()));
		sseRegistry.sendAfterCommit(userId, "MATCH_READY",
				new ChallengeEventDto(challenge.getId(), match.getId(), MatchStatus.READY.name()));
		NotificationRefDto matchRef = NotificationRefDto.match(challenge.getId(), match.getId());
		notificationService.notify(challenge.getChallenger(), NotificationType.MATCH_READY, challenged, matchRef);
		notificationService.notify(challenged, NotificationType.MATCH_READY, challenge.getChallenger(), matchRef);
		return new MatchCreatedDto(match.getId());
	}

	/**
	 * Subito e non dopo il commit: parte proprio quando la transazione viene annullata, e non annuncia
	 * una modifica salvata (la sfida resta PENDING e si può riaccettare).
	 */
	private void notifyMatchFailed(Challenge challenge, Match match) {
		ChallengeEventDto event = new ChallengeEventDto(challenge.getId(), match.getId(), MatchStatus.ENGINE_FAILED.name());
		sseRegistry.send(challenge.getChallenger().getId(), "MATCH_FAILED", event);
		sseRegistry.send(challenge.getChallenged().getId(), "MATCH_FAILED", event);
	}

	/** Esito dell'engine (enum GameOutcome): A = sfidante (player1), B = sfidato (player2). */
	static MatchOutcome mapOutcome(String outcome) {
		return switch (outcome) {
			case "PLAYER_A_WINS", "PLAYER1_WINS", "CHALLENGER_WINS" -> MatchOutcome.CHALLENGER_WIN;
			case "PLAYER_B_WINS", "PLAYER2_WINS", "CHALLENGED_WINS" -> MatchOutcome.CHALLENGED_WIN;
			case "DRAW" -> MatchOutcome.DRAW;
			default -> throw new IllegalArgumentException("Unknown engine outcome: " + outcome);
		};
	}

	@Transactional
	public void decline(String email, Long challengeId) {
		Player challenged = currentPlayer(email);
		expirationService.expireChallenge(challengeId);
		Challenge challenge = challengeRepo.findByIdAndChallengedIdForUpdate(challengeId, challenged.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Sfida non trovata"));
		requirePending(challenge);
		cancel(challenge, ChallengeCancelReason.DECLINED);
		sseRegistry.sendAfterCommit(challenge.getChallenger().getId(), "CHALLENGE_STATUS_CHANGED",
				new ChallengeEventDto(challenge.getId(), null, ChallengeStatus.DECLINED.name()));
		notificationService.notify(challenge.getChallenger(), NotificationType.CHALLENGE_DECLINED, challenged,
				NotificationRefDto.challenge(challenge.getId()));
	}

	@Transactional
	public void withdraw(String email, Long challengeId) {
		Player challenger = currentPlayer(email);
		expirationService.expireChallenge(challengeId);
		Challenge challenge = challengeRepo.findByIdAndChallengerIdForUpdate(challengeId, challenger.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Sfida non trovata"));
		requirePending(challenge);
		cancel(challenge, ChallengeCancelReason.WITHDRAWN);
		sseRegistry.sendAfterCommit(challenge.getChallenged().getId(), "CHALLENGE_STATUS_CHANGED",
				new ChallengeEventDto(challenge.getId(), null, ChallengeStatus.WITHDRAWN.name()));
		notificationService.notify(challenge.getChallenged(), NotificationType.CHALLENGE_CANCELLED, challenger,
				NotificationRefDto.challenge(challenge.getId()));
	}

	/** 409 CHALLENGE_NOT_PENDING; se è scaduta, con il motivo in fieldErrors.reason = ["EXPIRED"] (B3). */
	private void requirePending(Challenge challenge) {
		if (challenge.getStatus() == ChallengeStatus.EXPIRED) {
			throw new ApiException(HttpStatus.CONFLICT, ApiErrorCode.CHALLENGE_NOT_PENDING, "The challenge has expired",
					Map.of("reason", List.of(ChallengeStatus.EXPIRED.name())));
		}
		if (challenge.getStatus() != ChallengeStatus.PENDING) {
			throw new ConflictException(ApiErrorCode.CHALLENGE_NOT_PENDING, "The challenge is not pending");
		}
	}

	private void cancel(Challenge challenge, ChallengeCancelReason reason) {
		challenge.setStatus(reason == ChallengeCancelReason.DECLINED
				? ChallengeStatus.DECLINED
				: ChallengeStatus.WITHDRAWN);
		challenge.setCancelReason(reason);
		challenge.setUpdatedAt(LocalDateTime.now());
		challengeRepo.save(challenge);
	}

	private void lockPlayers(Long firstId, Long secondId) {
		long first = Math.min(firstId, secondId);
		long second = Math.max(firstId, secondId);
		playerRepo.findByForUpdate(first);
		playerRepo.findByForUpdate(second);
	}

	private Player currentPlayer(String email) {
		return playerRepo.findByAppUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
	}
}
