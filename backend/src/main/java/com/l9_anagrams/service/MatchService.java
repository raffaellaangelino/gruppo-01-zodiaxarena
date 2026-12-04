package com.l9_anagrams.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.PageRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.MatchResponseDto;
import com.l9_anagrams.dto.MatchResponseDto.MatchPlayerDto;
import com.l9_anagrams.dto.PlayerRefDto;
import com.l9_anagrams.dto.match.MatchHistoryDto;
import com.l9_anagrams.dto.mission.MatchRewardsDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.MatchResult;
import com.l9_anagrams.enums.MatchStatus;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class MatchService {
	private static final JsonMapper PAYLOAD_MAPPER = JsonMapper.builder().build();
	static final int DEFAULT_LIMIT = 20;
	static final int MAX_LIMIT = 50;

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
	 * Storico (§8.1): partite READY di chi guarda, dalla più recente. Filtri prima della paginazione.
	 * Se la partita non è ancora vista da chi guarda, result, endReason, finalHp e rounds sono null.
	 * Gli altri campi vengono da Match.outcome e dal GameResult salvato (engine_payload), mai ricalcolati.
	 *
	 * @param result     WIN, LOSS o DRAW dal punto di vista di chi guarda (anche partite non viste); null = tutte
	 * @param opponentId solo le partite contro questo giocatore; null = tutte
	 * @param cursor     nextCursor della pagina precedente
	 * @param limit      1-50, default 20
	 */
	@Transactional(readOnly = true)
	public MatchHistoryDto history(Long userId, String result, Long opponentId, String cursor, Integer limit) {
		Player viewer = currentPlayer(userId);
		int size = limit == null ? DEFAULT_LIMIT : limit;
		if (size < 1 || size > MAX_LIMIT) {
			throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
		}
		MatchResult wanted = parseResult(result);
		Cursor after = Cursor.parse(cursor);

		List<Match> rows = matchRepo.findHistory(
				viewer.getId(),
				opponentId != null, opponentId,
				wanted != null,
				wanted == null ? null : wanted.outcomeFor(true),
				wanted == null ? null : wanted.outcomeFor(false),
				after != null,
				after == null ? Cursor.NONE.completedAt() : after.completedAt(),
				after == null ? Cursor.NONE.id() : after.id(),
				PageRequest.of(0, size + 1));

		boolean more = rows.size() > size;
		List<Match> page = more ? rows.subList(0, size) : rows;
		String nextCursor = more ? Cursor.of(page.get(page.size() - 1)).encode() : null;
		return new MatchHistoryDto(page.stream().map(match -> historyItem(match, viewer)).toList(), nextCursor);
	}

	private static MatchHistoryDto.Item historyItem(Match match, Player viewer) {
		boolean challenger = isChallenger(match, viewer);
		Player opponent = challenger ? match.getChallenged() : match.getChallenger();
		Challenge challenge = match.getChallenge();
		boolean seen = (challenger ? challenge.getChallengerReadAt() : challenge.getChallengedReadAt()) != null;
		// Ogni riga è una partita READY tra i due: l'avversario è già stato affrontato
		PlayerRefDto opponentRef = PlayerRefDto.of(opponent, true);
		Instant playedAt = toInstant(match.getCompletedAt());
		if (!seen) {
			return new MatchHistoryDto.Item(match.getId(), playedAt, opponentRef, false, null, null, null, null);
		}
		JsonNode payload = PAYLOAD_MAPPER.readTree(match.getEnginePayload());
		String mySide = challenger ? "A" : "B";
		String otherSide = challenger ? "B" : "A";
		return new MatchHistoryDto.Item(
				match.getId(),
				playedAt,
				opponentRef,
				true,
				MatchResult.of(match.getOutcome(), challenger),
				textOrNull(payload.get("reason")),
				new MatchHistoryDto.FinalHp(
						payload.path("player" + mySide + "Pv").asInt(0),
						payload.path("player" + otherSide + "Pv").asInt(0)),
				payload.hasNonNull("roundsPlayed") ? payload.get("roundsPlayed").asInt() : null);
	}

	private static String textOrNull(JsonNode node) {
		return node == null || node.isNull() ? null : node.asString();
	}

	private static MatchResult parseResult(String result) {
		if (result == null || result.isBlank()) {
			return null;
		}
		try {
			return MatchResult.valueOf(result.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("result must be WIN, LOSS or DRAW");
		}
	}

	/** Le date di Match sono LocalDateTime nel fuso del server: in uscita diventano istanti UTC (§1.1). */
	static Instant toInstant(LocalDateTime dateTime) {
		return dateTime == null ? null : dateTime.atZone(ZoneId.systemDefault()).toInstant();
	}

	/**
	 * Cursore dello storico: l'ultima riga della pagina, (completedAt, id). Opaco per il frontend
	 * (base64url di "completedAt|id"): righe con lo stesso completedAt si distinguono per id.
	 */
	record Cursor(LocalDateTime completedAt, Long id) {
		/** Valori segnaposto per la prima pagina (la query li ignora). */
		static final Cursor NONE = new Cursor(LocalDateTime.of(1970, 1, 1, 0, 0), 0L);

		static Cursor of(Match match) {
			return new Cursor(match.getCompletedAt(), match.getId());
		}

		String encode() {
			String raw = completedAt + "|" + id;
			return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
		}

		static Cursor parse(String cursor) {
			if (cursor == null || cursor.isBlank()) {
				return null;
			}
			try {
				String raw = new String(Base64.getUrlDecoder().decode(cursor.trim()), StandardCharsets.UTF_8);
				int separator = raw.indexOf('|');
				if (separator < 0) {
					throw new IllegalArgumentException("Invalid cursor");
				}
				return new Cursor(LocalDateTime.parse(raw.substring(0, separator)),
						Long.valueOf(raw.substring(separator + 1)));
			} catch (IllegalArgumentException | DateTimeParseException e) {
				throw new IllegalArgumentException("Invalid cursor");
			}
		}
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
