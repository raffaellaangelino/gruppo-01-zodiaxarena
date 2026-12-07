package com.l9_anagrams.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.config.RewardsProperties;
import com.l9_anagrams.dto.home.ProgressDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckCardDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckCompletedEventDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckRequestDto;
import com.l9_anagrams.dto.mission.natal.NatalDeckResponseDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.NatalChart;
import com.l9_anagrams.entity.NatalChartTarget;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.NatalChartRepo;
import com.l9_anagrams.repo.OwnedPlanetSign;
import com.l9_anagrams.repo.PlanetRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.SignRepo;

/**
 * Mazzo natale: missione unica.
 *
 * <p>
 * Il giocatore indica data di nascita, ora (facoltativa) e Ascendente; il backend calcola le 8 carte
 * obiettivo (Sole dal segno registrato, Luna e pianeti dal cielo di quel momento, Ascendente dichiarato)
 * e salva solo quelle, che poi non si cambiano. Quando il giocatore possiede insieme tutte le carte,
 * di qualsiasi Casa, riceve i crediti una sola volta.
 *
 * <p>
 * {@link #checkCompletion} va chiamato ogni volta che il giocatore riceve carte (pacchetti, scambi,
 * Ascendente della stagione). Aggiorna il saldo sull'entità bloccata, senza update massivi: così non
 * svuota il persistence context del chiamante.
 */
@Service
public class NatalDeckService {
	public static final String EVENT_NATAL_DECK_COMPLETED = "NATAL_DECK_COMPLETED";
	public static final int TOTAL_CARDS = 8;
	private static final String SUN = "Sole";

	private final NatalChartRepo chartRepo;
	private final PlayerRepo playerRepo;
	private final PlayerCardRepo playerCardRepo;
	private final CardDefinitionRepo cardDefinitionRepo;
	private final PlanetRepo planetRepo;
	private final SignRepo signRepo;
	private final CreditTransactionRepo creditRepo;
	private final NatalChartCalculator calculator;
	private final SunSignCalculator sunSignCalculator;
	private final RewardPeriods periods;
	private final RewardsProperties properties;
	private final NotificationSseRegistry sseRegistry;

	public NatalDeckService(
			NatalChartRepo chartRepo,
			PlayerRepo playerRepo,
			PlayerCardRepo playerCardRepo,
			CardDefinitionRepo cardDefinitionRepo,
			PlanetRepo planetRepo,
			SignRepo signRepo,
			CreditTransactionRepo creditRepo,
			NatalChartCalculator calculator,
			SunSignCalculator sunSignCalculator,
			RewardPeriods periods,
			RewardsProperties properties,
			NotificationSseRegistry sseRegistry) {
		this.chartRepo = chartRepo;
		this.playerRepo = playerRepo;
		this.playerCardRepo = playerCardRepo;
		this.cardDefinitionRepo = cardDefinitionRepo;
		this.planetRepo = planetRepo;
		this.signRepo = signRepo;
		this.creditRepo = creditRepo;
		this.calculator = calculator;
		this.sunSignCalculator = sunSignCalculator;
		this.periods = periods;
		this.properties = properties;
		this.sseRegistry = sseRegistry;
	}

	/** Mazzo natale salvato con l'avanzamento; se non è ancora impostato, solo la ricompensa. */
	@Transactional(readOnly = true)
	public NatalDeckResponseDto get(Long playerId) {
		return chartRepo.findByPlayerId(playerId)
				.map(chart -> toResponse(chart, ownedBy(playerId)))
				.orElseGet(() -> new NatalDeckResponseDto(false, reward(), false, null, null, null, List.of()));
	}

	/**
	 * Le carte che si otterrebbero con questi dati, senza salvare nulla.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 * @throws ApiException              422 BIRTH_DATE_MISMATCH se la data non è nel segno solare registrato
	 * @throws IllegalArgumentException  400 VALIDATION_ERROR se l'Ascendente non è un segno
	 */
	@Transactional(readOnly = true)
	public NatalDeckResponseDto preview(Long playerId, NatalDeckRequestDto request) {
		Player player = playerRepo.findById(playerId).orElseThrow(NatalDeckService::playerNotFound);
		List<Target> targets = targets(player, request);
		Set<OwnedPlanetSign> owned = ownedBy(playerId);
		List<NatalDeckCardDto> cards = targets.stream()
				.map(target -> toCard(target.planet(), target.sign(), owned))
				.toList();
		return new NatalDeckResponseDto(false, reward(), false, null, request.birthTime() != null,
				progress(cards), cards);
	}

	/**
	 * Salva le carte obiettivo, una sola volta, e premia subito se il giocatore le possiede già tutte.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 * @throws ConflictException         409 NATAL_CHART_ALREADY_SET se il mazzo natale è già impostato
	 * @throws ApiException              422 BIRTH_DATE_MISMATCH se la data non è nel segno solare registrato
	 * @throws IllegalArgumentException  400 VALIDATION_ERROR se l'Ascendente non è un segno
	 */
	@Transactional
	public NatalDeckResponseDto setup(Long playerId, NatalDeckRequestDto request) {
		// Lock sul giocatore: due richieste concorrenti non creano due mazzi natali
		Player player = playerRepo.findByForUpdate(playerId).orElseThrow(NatalDeckService::playerNotFound);
		if (chartRepo.existsByPlayerId(playerId)) {
			throw new ConflictException(ApiErrorCode.NATAL_CHART_ALREADY_SET, "Natal deck already set");
		}
		List<Target> targets = targets(player, request);

		NatalChart chart = new NatalChart();
		chart.setPlayer(player);
		chart.setTimeKnown(request.birthTime() != null);
		chart.setCreatedAt(periods.now());
		targets.forEach(target -> chart.addTarget(target.planet(), target.sign()));
		chartRepo.save(chart);

		checkCompletion(playerId);
		return toResponse(chart, ownedBy(playerId));
	}

	/**
	 * Premia il mazzo natale se il giocatore ha appena completato la collezione.
	 *
	 * <p>
	 * Idempotente: non fa nulla se il mazzo non è impostato, è già premiato o manca ancora una carta.
	 * Gira nella transazione del chiamante, che deve aver già salvato le carte nuove.
	 *
	 * @return i crediti accreditati ora, 0 altrimenti
	 */
	@Transactional
	public int checkCompletion(Long playerId) {
		if (!chartRepo.existsByPlayerId(playerId)) {
			return 0;
		}
		// Lock prima di leggere completedAt: due transazioni concorrenti non premiano due volte
		Player player = playerRepo.findByForUpdate(playerId).orElseThrow(NatalDeckService::playerNotFound);
		NatalChart chart = chartRepo.findByPlayerId(playerId).orElse(null);
		if (chart == null || chart.isCompleted()) {
			return 0;
		}
		Set<OwnedPlanetSign> owned = ownedBy(playerId);
		boolean complete = chart.getTargets().stream().allMatch(target -> owns(owned, target));
		if (!complete) {
			return 0;
		}

		int reward = reward();
		Instant now = periods.now();
		chart.setCompletedAt(now);
		creditRepo.save(CreditTransaction.forNatalDeck(player, chart, reward, now));
		player.setCredits(player.getCredits() + reward);

		NatalDeckCompletedEventDto event = new NatalDeckCompletedEventDto(reward);
		AfterCommit.run(() -> sseRegistry.send(playerId, EVENT_NATAL_DECK_COMPLETED, event));
		return reward;
	}

	// ------------------------------------------------------------ Calcolo

	/**
	 * Le 8 carte obiettivo in ordine: Sole, Luna, Mercurio, Venere, Marte, Giove, Saturno, Ascendente.
	 *
	 * @throws ApiException 422 BIRTH_DATE_MISMATCH se la data non è nel segno solare registrato
	 */
	private List<Target> targets(Player player, NatalDeckRequestDto request) {
		String sunSignName = sunSignCalculator.calculateName(request.birthDate());
		Sign sunSign = player.getSunSign();
		if (sunSign != null && !sunSign.getName().equalsIgnoreCase(sunSignName)) {
			throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ApiErrorCode.BIRTH_DATE_MISMATCH,
					"Birth date does not match the registered Sun sign");
		}
		Sign ascendant = signByName(request.ascendant());

		List<Target> targets = new ArrayList<>(TOTAL_CARDS);
		targets.add(new Target(planet(SUN), sunSign != null ? sunSign : sign(sunSignName)));
		Map<String, String> planetSigns = calculator.planetSigns(request.birthDate(), request.birthTime());
		planetSigns.forEach((planetName, signName) -> targets.add(new Target(planet(planetName), sign(signName))));
		targets.add(new Target(null, ascendant));
		return targets;
	}

	private Sign signByName(String name) {
		String wanted = name == null ? "" : name.trim();
		return signRepo.findAll().stream()
				.filter(sign -> sign.getName().equalsIgnoreCase(wanted))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown ascendant sign: " + name));
	}

	private Sign sign(String name) {
		return signRepo.findByName(name)
				.orElseThrow(() -> new IllegalStateException("Sign seed data is missing: " + name));
	}

	private Planet planet(String name) {
		return planetRepo.findByName(name)
				.orElseThrow(() -> new IllegalStateException("Planet seed data is missing: " + name));
	}

	// ------------------------------------------------------------ Risposta

	private NatalDeckResponseDto toResponse(NatalChart chart, Set<OwnedPlanetSign> owned) {
		List<NatalDeckCardDto> cards = chart.getTargets().stream()
				.map(target -> toCard(target.getPlanet(), target.getSign(), owned))
				.toList();
		return new NatalDeckResponseDto(true, reward(), chart.isCompleted(), chart.getCompletedAt(),
				chart.isTimeKnown(), progress(cards), cards);
	}

	private NatalDeckCardDto toCard(Planet planet, Sign sign, Set<OwnedPlanetSign> owned) {
		Long cardDefinitionId = (planet == null
				? cardDefinitionRepo.findBySignIdAndPlanetIsNull(sign.getId())
				: cardDefinitionRepo.findByPlanetIdAndSignId(planet.getId(), sign.getId()))
				.map(CardDefinition::getId)
				.orElse(null);
		return new NatalDeckCardDto(
				planet == null ? null : planet.getName().toUpperCase(Locale.ROOT),
				sign.getName().toUpperCase(Locale.ROOT),
				cardDefinitionId,
				owned.contains(key(planet, sign)));
	}

	private static ProgressDto progress(List<NatalDeckCardDto> cards) {
		int done = (int) cards.stream().filter(NatalDeckCardDto::owned).count();
		return new ProgressDto(done, cards.size());
	}

	private Set<OwnedPlanetSign> ownedBy(Long playerId) {
		return new HashSet<>(playerCardRepo.findOwnedPlanetSigns(playerId));
	}

	private static boolean owns(Set<OwnedPlanetSign> owned, NatalChartTarget target) {
		return owned.contains(key(target.getPlanet(), target.getSign()));
	}

	private static OwnedPlanetSign key(Planet planet, Sign sign) {
		return new OwnedPlanetSign(planet == null ? null : planet.getId(), sign.getId());
	}

	private int reward() {
		return properties.natalDeck();
	}

	private static ResourceNotFoundException playerNotFound() {
		return new ResourceNotFoundException("Giocatore non trovato");
	}

	private record Target(Planet planet, Sign sign) {
	}
}
