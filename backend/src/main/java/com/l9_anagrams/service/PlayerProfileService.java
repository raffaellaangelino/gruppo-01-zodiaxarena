package com.l9_anagrams.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.PlayerRefDto;
import com.l9_anagrams.dto.faction.FactionDto;
import com.l9_anagrams.dto.profile.HeadToHeadDto;
import com.l9_anagrams.dto.profile.MyProfileDto;
import com.l9_anagrams.dto.profile.PlayerStatsDto;
import com.l9_anagrams.dto.profile.PublicProfileDto;
import com.l9_anagrams.dto.profile.RecentOpponentsDto;
import com.l9_anagrams.dto.profile.ShowcaseDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.MatchResult;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;

/**
 * Profilo personale e pubblico, vetrina e avversari recenti (contratto §10.2–10.4).
 *
 * <p>
 * Statistiche e scontri diretti contano solo le partite READY salvate ({@code Match.outcome}), viste o no.
 * Tutti i metodi danno 404 RESOURCE_NOT_FOUND se l'utente non ha un giocatore.
 */
@Service
public class PlayerProfileService {
	static final int SHOWCASE_MAX = 6;
	static final int RECENT_OPPONENTS_LIMIT = 10;

	private final PlayerRepo playerRepo;
	private final MatchRepo matchRepo;
	private final ChallengeRepo challengeRepo;
	private final PlayerCardRepo playerCardRepo;
	private final PlayerCardService playerCardService;

	public PlayerProfileService(PlayerRepo playerRepo, MatchRepo matchRepo, ChallengeRepo challengeRepo,
			PlayerCardRepo playerCardRepo, PlayerCardService playerCardService) {
		this.playerRepo = playerRepo;
		this.matchRepo = matchRepo;
		this.challengeRepo = challengeRepo;
		this.playerCardRepo = playerCardRepo;
		this.playerCardService = playerCardService;
	}

	/** Profilo del giocatore autenticato (§10.3), con la Fazione sempre visibile. */
	@Transactional(readOnly = true)
	public MyProfileDto myProfile(Long userId) {
		Player me = currentPlayer(userId);
		return new MyProfileDto(
				me.getNickName(),
				signCode(me),
				FactionDto.of(me.getGod()),
				me.getCreatedAt(),
				stats(me.getId()),
				visibleShowcase(me),
				playerCardService.progress(me.getId()));
	}

	/**
	 * Sostituisce la vetrina con al massimo 6 carte del catalogo, nell'ordine dato.
	 *
	 * @throws ApiException           400 VALIDATION_ERROR se le carte sono più di 6, ripetute o {@code null}
	 * @throws RuleViolationException 422 CARD_NOT_OWNED se una carta non è posseduta, con gli id in
	 *                                {@code fieldErrors.rules}
	 */
	@Transactional
	public ShowcaseDto updateShowcase(Long userId, ShowcaseDto request) {
		List<Long> cardIds = request.cardIds();
		if (cardIds == null || cardIds.size() > SHOWCASE_MAX || cardIds.stream().anyMatch(Objects::isNull)) {
			throw validation("cardIds", "SIZE", "cardIds must contain at most " + SHOWCASE_MAX + " card ids");
		}
		if (new HashSet<>(cardIds).size() != cardIds.size()) {
			throw validation("cardIds", "DUPLICATE", "cardIds must not contain the same card twice");
		}
		Player me = currentPlayer(userId);
		Set<Long> owned = new HashSet<>(playerCardRepo.findOwnedCardDefinitionIds(me.getId()));
		List<String> notOwned = cardIds.stream()
				.filter(id -> !owned.contains(id))
				.map(String::valueOf)
				.toList();
		if (!notOwned.isEmpty()) {
			throw new RuleViolationException(ApiErrorCode.CARD_NOT_OWNED, notOwned);
		}
		me.getShowcaseCardIds().clear();
		me.getShowcaseCardIds().addAll(cardIds);
		playerRepo.save(me);
		return new ShowcaseDto(List.copyOf(cardIds));
	}

	/**
	 * Profilo pubblico (§10.4): solo dati pubblici.
	 *
	 * <p>
	 * La Fazione si vede solo se i due si sono già affrontati (spoiler accettato). Sul proprio profilo
	 * {@code headToHead} e {@code pendingChallengeId} sono {@code null} e {@code isMe} è {@code true}.
	 *
	 * @param nickname senza distinguere maiuscole e minuscole
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il nickname non esiste
	 */
	@Transactional(readOnly = true)
	public PublicProfileDto publicProfile(Long userId, String nickname) {
		Player me = currentPlayer(userId);
		Player player = playerRepo.findByNickNameIgnoreCase(nickname == null ? "" : nickname.trim())
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato"));
		boolean isMe = player.getId().equals(me.getId());
		boolean faced = !isMe && matchRepo.existsReadyBetween(me.getId(), player.getId());
		return new PublicProfileDto(
				player.getId(),
				player.getNickName(),
				signCode(player),
				isMe || faced ? FactionDto.of(player.getGod()) : null,
				faced,
				player.getCreatedAt(),
				stats(player.getId()),
				visibleShowcase(player),
				isMe ? null : headToHead(me.getId(), player.getId()),
				isMe ? null : challengeRepo.findPendingIdsBetween(me.getId(), player.getId()).stream().findFirst().orElse(null),
				isMe);
	}

	/**
	 * Avversari recenti (§10.2): avversari delle partite READY, dall'ultima partita più recente.
	 *
	 * <p>
	 * Ciascuno compare una volta sola, al massimo 10, senza chi chiama. Sono tutti già affrontati:
	 * {@code faction} è quella attuale.
	 */
	@Transactional(readOnly = true)
	public RecentOpponentsDto recentOpponents(Long userId) {
		Player me = currentPlayer(userId);
		Map<Long, Long> pendingByOpponent = pendingChallengesByOpponent(me.getId());
		List<RecentOpponentsDto.Item> items = new ArrayList<>();
		for (Object[] row : matchRepo.findRecentOpponents(me.getId(), PageRequest.of(0, RECENT_OPPONENTS_LIMIT))) {
			Player opponent = (Player) row[0];
			items.add(new RecentOpponentsDto.Item(
					PlayerRefDto.of(opponent, true), pendingByOpponent.get(opponent.getId()), false));
		}
		return new RecentOpponentsDto(items);
	}

	// --------------------------------------------------------------------------------------------

	/** Statistiche del giocatore su tutte le sue partite READY, da sfidante e da sfidato. */
	PlayerStatsDto stats(Long playerId) {
		Counts counts = new Counts();
		counts.add(matchRepo.countOutcomesAsChallenger(playerId), true);
		counts.add(matchRepo.countOutcomesAsChallenged(playerId), false);
		return PlayerStatsDto.EMPTY.plus(counts.wins, counts.losses, counts.draws);
	}

	/** Scontri diretti tra chi guarda e l'altro giocatore, dal punto di vista di chi guarda. */
	HeadToHeadDto headToHead(Long viewerId, Long otherId) {
		Counts counts = new Counts();
		counts.add(matchRepo.countOutcomesBetween(viewerId, otherId), true);
		counts.add(matchRepo.countOutcomesBetween(otherId, viewerId), false);
		return new HeadToHeadDto(counts.wins, counts.losses, counts.draws);
	}

	/** La vetrina salvata, senza le carte che il giocatore non possiede più (riciclate o scambiate). */
	private List<Long> visibleShowcase(Player player) {
		if (player.getShowcaseCardIds().isEmpty()) {
			return List.of();
		}
		Set<Long> owned = new HashSet<>(playerCardRepo.findOwnedCardDefinitionIds(player.getId()));
		return new LinkedHashSet<>(player.getShowcaseCardIds()).stream().filter(owned::contains).toList();
	}

	private Map<Long, Long> pendingChallengesByOpponent(Long playerId) {
		Map<Long, Long> pending = new HashMap<>();
		for (Challenge challenge : challengeRepo.findByChallengerIdAndStatus(playerId, ChallengeStatus.PENDING)) {
			pending.put(challenge.getChallenged().getId(), challenge.getId());
		}
		for (Challenge challenge : challengeRepo.findByChallengedIdAndStatus(playerId, ChallengeStatus.PENDING)) {
			pending.put(challenge.getChallenger().getId(), challenge.getId());
		}
		return pending;
	}

	/** Codice del segno del Sole come nel contratto ({@code LEONE}); {@code null} se manca. */
	private static String signCode(Player player) {
		return player.getSunSign() == null ? null : player.getSunSign().getName().toUpperCase(Locale.ROOT);
	}

	private static ApiException validation(String field, String code, String message) {
		return new ApiException(HttpStatus.BAD_REQUEST, ApiErrorCode.VALIDATION_ERROR, message,
				Map.of(field, List.of(code)));
	}

	private Player currentPlayer(Long userId) {
		return playerRepo.findByAppUserId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
	}

	/** Esiti contati dal punto di vista di un giocatore, dalle righe {@code [MatchOutcome, Long]} di {@code MatchRepo}. */
	private static final class Counts {
		long wins;
		long losses;
		long draws;

		void add(List<Object[]> rows, boolean asChallenger) {
			for (Object[] row : rows) {
				long count = ((Number) row[1]).longValue();
				switch (MatchResult.of((MatchOutcome) row[0], asChallenger)) {
					case WIN -> wins += count;
					case LOSS -> losses += count;
					case DRAW -> draws += count;
				}
			}
		}
	}
}
