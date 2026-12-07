package com.l9_anagrams.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.config.RewardsProperties;
import com.l9_anagrams.dto.home.ProgressDto;
import com.l9_anagrams.dto.mission.MatchRewardsDto;
import com.l9_anagrams.dto.mission.MatchRewardsDto.CompletedMissionDto;
import com.l9_anagrams.dto.mission.MissionCompletedEventDto;
import com.l9_anagrams.dto.mission.MissionItemDto;
import com.l9_anagrams.dto.mission.MissionPeriodDto;
import com.l9_anagrams.dto.mission.MissionsResponseDto;
import com.l9_anagrams.dto.mission.SpecialMissionDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.PlayerMissionProgress;
import com.l9_anagrams.entity.SeasonAscendantGrant;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.MissionDefinitionRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerMissionProgressRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.SeasonAscendantGrantRepo;
import com.l9_anagrams.repo.SignRepo;

/**
 * Missioni: avanzamento, completamento con accredito automatico (niente "Riscuoti") e lettura.
 *
 * <p>
 * Le missioni avanzano a fine sfida e quando si guarda un Rotolo. {@link #advanceForMatch} non
 * aggiorna il saldo: restituisce i crediti da accreditare, e il chiamante fa un solo
 * {@code PlayerRepo.addCredits} alla fine, perché svuota il persistence context.
 * L'evento {@code MISSION_COMPLETED} parte dopo il commit.
 */
@Service
public class MissionService {
	private static final Logger log = LoggerFactory.getLogger(MissionService.class);

	private final MissionDefinitionRepo missionRepo;
	private final PlayerMissionProgressRepo progressRepo;
	private final CreditTransactionRepo creditRepo;
	private final SeasonAscendantGrantRepo grantRepo;
	private final PlayerRepo playerRepo;
	private final PlayerCardRepo playerCardRepo;
	private final CardDefinitionRepo cardDefinitionRepo;
	private final SignRepo signRepo;
	private final SunSignCalculator sunSignCalculator;
	private final RewardPeriods periods;
	private final RewardsProperties properties;
	private final NotificationSseRegistry sseRegistry;
	private final NatalDeckService natalDeckService;

	public MissionService(
			MissionDefinitionRepo missionRepo,
			PlayerMissionProgressRepo progressRepo,
			CreditTransactionRepo creditRepo,
			SeasonAscendantGrantRepo grantRepo,
			PlayerRepo playerRepo,
			PlayerCardRepo playerCardRepo,
			CardDefinitionRepo cardDefinitionRepo,
			SignRepo signRepo,
			SunSignCalculator sunSignCalculator,
			RewardPeriods periods,
			RewardsProperties properties,
			NotificationSseRegistry sseRegistry,
			NatalDeckService natalDeckService) {
		this.missionRepo = missionRepo;
		this.progressRepo = progressRepo;
		this.creditRepo = creditRepo;
		this.grantRepo = grantRepo;
		this.playerRepo = playerRepo;
		this.playerCardRepo = playerCardRepo;
		this.cardDefinitionRepo = cardDefinitionRepo;
		this.signRepo = signRepo;
		this.sunSignCalculator = sunSignCalculator;
		this.periods = periods;
		this.properties = properties;
		this.sseRegistry = sseRegistry;
		this.natalDeckService = natalDeckService;
	}

	// ------------------------------------------------------------ Avanzamento

	/**
	 * Fa avanzare le missioni sulle partite per una sfida premiata al giocatore.
	 *
	 * <p>
	 * Le sfide non premiate non vanno passate qui (anti-farming).
	 *
	 * @param player già bloccato dal chiamante con {@code PlayerRepo.findByForUpdate}
	 * @return crediti delle missioni completate, da accreditare
	 */
	@Transactional
	public long advanceForMatch(Player player, Match match, MatchFacts facts) {
		LocalDate today = periods.today();
		List<MissionDefinition> missions = available(today).stream()
				.filter(mission -> mission.getType().isMatchBased())
				.toList();
		if (missions.isEmpty()) {
			return 0;
		}
		SignType seasonElement = missions.stream().anyMatch(m -> m.getType() == MissionType.WIN_WITH_SEASON_ELEMENT)
				? seasonElement(today)
				: null;

		long credits = 0;
		for (MissionDefinition mission : missions) {
			boolean newOpponent = mission.getType() == MissionType.DISTINCT_OPPONENTS
					&& isNewOpponent(facts, mission.getPeriod(), today);
			int increment = MissionRules.increment(mission, facts, seasonElement, newOpponent);
			credits += advance(player, mission, today, increment, match);
		}
		return credits;
	}

	/**
	 * Il giocatore ha visto un Rotolo per la prima volta: avanza {@code WATCH_REPLAYS} e accredita
	 * subito le missioni completate.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 */
	@Transactional
	public void onReplaySeen(Long playerId) {
		LocalDate today = periods.today();
		List<MissionDefinition> missions = available(today).stream()
				.filter(mission -> mission.getType() == MissionType.WATCH_REPLAYS)
				.toList();
		if (missions.isEmpty()) {
			return;
		}
		Player player = playerRepo.findByForUpdate(playerId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato"));
		long credits = 0;
		for (MissionDefinition mission : missions) {
			credits += advance(player, mission, today, 1, null);
		}
		if (credits > 0) {
			playerRepo.addCredits(playerId, credits);
		}
	}

	/**
	 * Avanza una missione nel periodo in corso, senza superare l'obiettivo.
	 *
	 * @param match la partita che la completa; {@code null} per {@code WATCH_REPLAYS}
	 * @return la ricompensa se la missione si è completata ora, altrimenti 0
	 */
	private long advance(Player player, MissionDefinition mission, LocalDate today, int increment, Match match) {
		if (increment <= 0) {
			return 0;
		}
		LocalDate periodStart = periods.periodStart(mission.getPeriod(), today);
		PlayerMissionProgress progress = progressRepo
				.findByPlayerIdAndMissionIdAndPeriodStart(player.getId(), mission.getId(), periodStart)
				.orElseGet(() -> newProgress(player, mission, periodStart));
		if (progress.isCompleted()) {
			return 0;
		}
		progress.setProgress(Math.min(mission.getTarget(), progress.getProgress() + increment));
		if (progress.getProgress() < mission.getTarget()) {
			progressRepo.save(progress);
			return 0;
		}

		Instant now = periods.now();
		progress.setCompletedAt(now);
		progress.setCompletedByMatch(match);
		progress = progressRepo.save(progress);
		creditRepo.save(CreditTransaction.forMission(player, progress, mission.getReward(), now));

		Long ascendantCardId = mission.getPeriod() == MissionPeriod.SPECIAL_WEEKLY
				? grantSeasonAscendant(player, match, today, now)
				: null;
		MissionCompletedEventDto event = new MissionCompletedEventDto(mission.getId(), mission.getTitle(),
				mission.getPeriod(), mission.getReward(), ascendantCardId);
		Long playerId = player.getId();
		AfterCommit.run(() -> sseRegistry.send(playerId, "MISSION_COMPLETED", event));
		return mission.getReward();
	}

	private static PlayerMissionProgress newProgress(Player player, MissionDefinition mission, LocalDate periodStart) {
		PlayerMissionProgress progress = new PlayerMissionProgress();
		progress.setPlayer(player);
		progress.setMission(mission);
		progress.setPeriodStart(periodStart);
		progress.setProgress(0);
		return progress;
	}

	/**
	 * Ascendente del segno della stagione, la prima volta che il giocatore completa la missione
	 * speciale nella stagione zodiacale ("una volta al mese" del regolamento).
	 *
	 * <p>
	 * Se lo possiede già, riceve comunque una nuova copia.
	 *
	 * @return id della carta ricevuta; {@code null} se l'ha già ricevuto in questa stagione
	 *         o la carta manca dal catalogo
	 */
	private Long grantSeasonAscendant(Player player, Match match, LocalDate today, Instant now) {
		LocalDate seasonStart = sunSignCalculator.seasonStart(today);
		if (grantRepo.existsByPlayerIdAndSeasonStart(player.getId(), seasonStart)) {
			return null;
		}
		String signName = sunSignCalculator.calculateName(today);
		CardDefinition ascendant = signRepo.findByName(signName)
				.flatMap(sign -> cardDefinitionRepo.findBySignIdAndPlanetIsNull(sign.getId()))
				.orElse(null);
		if (ascendant == null) {
			log.warn("Season Ascendant for {} is missing from the catalog: not granted", signName);
			return null;
		}
		PlayerCard card = playerCardRepo.save(PlayerCard.received(player, ascendant));
		SeasonAscendantGrant grant = new SeasonAscendantGrant();
		grant.setPlayer(player);
		grant.setSeasonStart(seasonStart);
		grant.setCardDefinition(ascendant);
		grant.setPlayerCard(card);
		grant.setMatch(match);
		grant.setGrantedAt(now);
		grantRepo.save(grant);
		// L'Ascendente ricevuto può completare il mazzo natale
		natalDeckService.checkCompletion(player.getId());
		return ascendant.getId();
	}

	/** L'avversario non compare tra le altre sfide premiate al giocatore nel periodo. */
	private boolean isNewOpponent(MatchFacts facts, MissionPeriod period, LocalDate today) {
		Instant from = periods.startOf(periods.periodStart(period, today));
		Instant to = periods.startOf(periods.periodEnd(period, today));
		return creditRepo.findRewardedMatches(facts.playerId(), from, to).stream()
				.filter(match -> !match.getId().equals(facts.matchId()))
				.noneMatch(match -> match.getChallenger().getId().equals(facts.opponentId())
						|| match.getChallenged().getId().equals(facts.opponentId()));
	}

	private SignType seasonElement(LocalDate today) {
		return signRepo.findByName(sunSignCalculator.calculateName(today))
				.map(sign -> sign.getType())
				.orElse(null);
	}

	private List<MissionDefinition> available(LocalDate today) {
		return missionRepo.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
				.filter(mission -> mission.isAvailableOn(today))
				.toList();
	}

	// ------------------------------------------------------------ Lettura

	/** Tavola delle missioni disponibili oggi, per periodo, con l'avanzamento del giocatore. */
	@Transactional(readOnly = true)
	public MissionsResponseDto getMissions(Long playerId) {
		LocalDate today = periods.today();
		List<MissionDefinition> missions = available(today);
		Map<MissionPeriod, LocalDate> starts = Map.of(
				MissionPeriod.DAILY, periods.periodStart(MissionPeriod.DAILY, today),
				MissionPeriod.WEEKLY, periods.periodStart(MissionPeriod.WEEKLY, today),
				MissionPeriod.SPECIAL_WEEKLY, periods.periodStart(MissionPeriod.SPECIAL_WEEKLY, today),
				MissionPeriod.MONTHLY, periods.periodStart(MissionPeriod.MONTHLY, today));
		Map<Long, PlayerMissionProgress> progress = currentProgress(playerId, missions, starts);

		SpecialMissionDto special = missions.stream()
				.filter(mission -> mission.getPeriod() == MissionPeriod.SPECIAL_WEEKLY)
				.findFirst()
				.map(mission -> special(playerId, mission, progress.get(mission.getId()), today))
				.orElse(null);

		return new MissionsResponseDto(
				period(MissionPeriod.DAILY, missions, progress),
				period(MissionPeriod.WEEKLY, missions, progress),
				special,
				period(MissionPeriod.MONTHLY, missions, progress),
				rewardedChallengesToday(playerId));
	}

	/** Sfide premiate oggi su quelle premiabili (Home e Missioni). */
	@Transactional(readOnly = true)
	public ProgressDto rewardedChallengesToday(Long playerId) {
		LocalDate today = periods.today();
		long done = creditRepo.countRewardedChallenges(playerId, periods.startOf(today),
				periods.startOf(today.plusDays(1)));
		int total = properties.challenge().dailyLimit();
		return new ProgressDto((int) Math.min(done, total), total);
	}

	/** Missioni giornaliere completate oggi su quelle attive (Home). */
	@Transactional(readOnly = true)
	public ProgressDto dailyMissionsToday(Long playerId) {
		LocalDate today = periods.today();
		List<MissionDefinition> daily = available(today).stream()
				.filter(mission -> mission.getPeriod() == MissionPeriod.DAILY)
				.toList();
		Map<Long, PlayerMissionProgress> progress = currentProgress(playerId, daily,
				Map.of(MissionPeriod.DAILY, today));
		int done = (int) progress.values().stream().filter(PlayerMissionProgress::isCompleted).count();
		return new ProgressDto(done, daily.size());
	}

	/**
	 * Premi di una partita per chi guarda, per il Rotolo.
	 *
	 * @return 0 crediti se la sfida non è stata premiata al giocatore
	 */
	@Transactional(readOnly = true)
	public MatchRewardsDto rewardsFor(Long playerId, Long matchId) {
		long credits = creditRepo.findByPlayerIdAndMatchId(playerId, matchId)
				.map(CreditTransaction::getAmount)
				.orElse(0L);
		List<CompletedMissionDto> missions = progressRepo.findByPlayerIdAndCompletedByMatchId(playerId, matchId).stream()
				.map(PlayerMissionProgress::getMission)
				.sorted(Comparator.comparing(MissionDefinition::getPeriod)
						.thenComparing(MissionDefinition::getSortOrder)
						.thenComparing(MissionDefinition::getId))
				.map(mission -> new CompletedMissionDto(mission.getId(), mission.getTitle(), mission.getReward()))
				.toList();
		Long ascendant = grantRepo.findByPlayerIdAndMatchId(playerId, matchId)
				.map(grant -> grant.getCardDefinition().getId())
				.orElse(null);
		return new MatchRewardsDto(credits, missions, ascendant);
	}

	/** Avanzamento nel periodo in corso, per id della missione. */
	private Map<Long, PlayerMissionProgress> currentProgress(Long playerId, List<MissionDefinition> missions,
			Map<MissionPeriod, LocalDate> starts) {
		Set<Long> ids = missions.stream().map(MissionDefinition::getId).collect(Collectors.toSet());
		return progressRepo.findByPlayerIdAndPeriodStartIn(playerId, Set.copyOf(starts.values())).stream()
				.filter(row -> ids.contains(row.getMission().getId()))
				.filter(row -> Objects.equals(row.getPeriodStart(), starts.get(row.getMission().getPeriod())))
				.collect(Collectors.toMap(row -> row.getMission().getId(), Function.identity(), (a, b) -> a));
	}

	private MissionPeriodDto period(MissionPeriod period, List<MissionDefinition> missions,
			Map<Long, PlayerMissionProgress> progress) {
		List<MissionItemDto> items = missions.stream()
				.filter(mission -> mission.getPeriod() == period)
				.map(mission -> item(mission, progress.get(mission.getId())))
				.toList();
		return new MissionPeriodDto(periods.renewsAt(period), items);
	}

	private static MissionItemDto item(MissionDefinition mission, PlayerMissionProgress progress) {
		return new MissionItemDto(mission.getId(), mission.getTitle(), progressOf(mission, progress),
				mission.getReward(), progress != null && progress.isCompleted());
	}

	private SpecialMissionDto special(Long playerId, MissionDefinition mission, PlayerMissionProgress progress,
			LocalDate today) {
		return new SpecialMissionDto(
				mission.getId(),
				mission.getTitle(),
				progressOf(mission, progress),
				mission.getReward(),
				sunSignCalculator.calculateName(today).toUpperCase(Locale.ROOT),
				progress != null && progress.isCompleted(),
				grantRepo.existsByPlayerIdAndSeasonStart(playerId, sunSignCalculator.seasonStart(today)),
				periods.renewsAt(MissionPeriod.SPECIAL_WEEKLY));
	}

	private static ProgressDto progressOf(MissionDefinition mission, PlayerMissionProgress progress) {
		return new ProgressDto(progress == null ? 0 : progress.getProgress(), mission.getTarget());
	}
}
