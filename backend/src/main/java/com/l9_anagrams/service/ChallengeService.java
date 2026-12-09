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
import com.l9_anagrams.dto.ChallengeEventDto;
import com.l9_anagrams.dto.ChallengeItemDto;
import com.l9_anagrams.dto.ChallengeListResponseDto;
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
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.exception.EngineClientException;
import com.l9_anagrams.integration.engine.exception.EngineErrors;
import com.l9_anagrams.integration.engine.mapper.ChallengeEngineMapper;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

import tools.jackson.databind.JsonNode;

/**
 * Sfide tra giocatori: creazione, risposta e partita giocata dall'engine.
 *
 * <p>
 * Ogni sfida usa le copie dei mazzi fatte al momento della creazione e dell'accettazione.
 * La partita si gioca tutta all'accettazione: l'esito, i crediti e le missioni si salvano
 * nella stessa transazione, quindi un errore lascia la sfida PENDING e si può riaccettare.
 * Eventi SSE e notifiche partono dopo il commit.
 */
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

	/**
	 * Lancia una sfida con un proprio mazzo. Tra due giocatori ce ne può essere una sola PENDING,
	 * in qualunque direzione.
	 *
	 * @throws ConflictException         409 CANNOT_CHALLENGE_SELF se l'avversario è il giocatore stesso
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se l'avversario o il mazzo non esistono
	 * @throws ConflictException         409 CHALLENGE_ALREADY_PENDING se tra i due c'è già una sfida in attesa
	 * @throws RuleViolationException    422 DECK_INVALID se manca la Fazione o il mazzo non è valido
	 * @throws ApiException              503 ENGINE_UNAVAILABLE se l'engine non risponde
	 */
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

	/**
	 * Sfide di una casella.
	 *
	 * @param box {@code TO_PLAY}: ricevute PENDING e giocate non ancora lette;
	 *            {@code SENT}: tutte quelle lanciate
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se la casella non è una delle due
	 */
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

	/**
	 * Accetta una sfida ricevuta e fa giocare la partita all'engine.
	 *
	 * <p>
	 * Prima porta a EXPIRED la sfida se è scaduta, in una transazione propria che resta salvata
	 * anche col 409. Se l'engine fallisce, i due giocatori ricevono subito {@code MATCH_FAILED}.
	 *
	 * @param userId da {@code AppUserPrincipal.userId()}
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la sfida o il mazzo non esistono,
	 *                                   o la sfida non è rivolta al giocatore
	 * @throws ApiException              409 CHALLENGE_NOT_PENDING se è scaduta, con {@code reason = EXPIRED} (B3)
	 * @throws ConflictException         409 CHALLENGE_NOT_PENDING se non è più in attesa
	 * @throws RuleViolationException    422 DECK_INVALID se manca la Fazione o il mazzo non è valido
	 * @throws ApiException              503 ENGINE_UNAVAILABLE se l'engine non risponde
	 * @throws ApiException              502 INVALID_ENGINE_RESPONSE se l'engine non dà un esito riconoscibile
	 */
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

	/**
	 * Esito dell'engine ({@code GameOutcome}): A è lo sfidante (player1), B lo sfidato (player2).
	 *
	 * @throws IllegalArgumentException se l'esito non è riconosciuto
	 */
	static MatchOutcome mapOutcome(String outcome) {
		return switch (outcome) {
			case "PLAYER_A_WINS", "PLAYER1_WINS", "CHALLENGER_WINS" -> MatchOutcome.CHALLENGER_WIN;
			case "PLAYER_B_WINS", "PLAYER2_WINS", "CHALLENGED_WINS" -> MatchOutcome.CHALLENGED_WIN;
			case "DRAW" -> MatchOutcome.DRAW;
			default -> throw new IllegalArgumentException("Unknown engine outcome: " + outcome);
		};
	}

	/**
	 * Rifiuta una sfida ricevuta.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la sfida non esiste o non è rivolta al giocatore
	 * @throws ApiException              409 CHALLENGE_NOT_PENDING se è scaduta, con {@code reason = EXPIRED} (B3)
	 * @throws ConflictException         409 CHALLENGE_NOT_PENDING se non è più in attesa
	 */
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

	/**
	 * Ritira una sfida lanciata.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la sfida non esiste o non è del giocatore
	 * @throws ApiException              409 CHALLENGE_NOT_PENDING se è scaduta, con {@code reason = EXPIRED} (B3)
	 * @throws ConflictException         409 CHALLENGE_NOT_PENDING se non è più in attesa
	 */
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

	/**
	 * La sfida deve essere ancora in attesa.
	 *
	 * @throws ApiException      409 CHALLENGE_NOT_PENDING se è scaduta, con {@code fieldErrors.reason = ["EXPIRED"]} (B3)
	 * @throws ConflictException 409 CHALLENGE_NOT_PENDING se non è PENDING per un altro motivo
	 */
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

	/** Blocca i due giocatori in ordine di id crescente, come {@link ChallengeRewardService}, per evitare deadlock. */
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
