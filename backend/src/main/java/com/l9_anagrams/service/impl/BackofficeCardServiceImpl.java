package com.l9_anagrams.service.impl;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.backoffice.BackofficeCardCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardUpdateDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PlanetRepo;
import com.l9_anagrams.repo.SignRepo;
import com.l9_anagrams.service.BackofficeAuditLogger;
import com.l9_anagrams.service.BackofficeAuditLogger.Action;
import com.l9_anagrams.service.BackofficeAuditLogger.Entity;
import com.l9_anagrams.service.BackofficeCardService;
import com.l9_anagrams.service.TrainingService;

/** Implementa {@link BackofficeCardService} e protegge le carte senza le quali il gioco si rompe. */
@Service
public class BackofficeCardServiceImpl implements BackofficeCardService {

    /** La carta del Sole nel segno del giocatore è la prima carta di ogni account nuovo. */
    static final String SUN_PLANET_NAME = "Sole";

    private final CardDefinitionRepo cardDefinitionRepo;
    private final SignRepo signRepo;
    private final PlanetRepo planetRepo;
    private final PackDefinitionRepo packDefinitionRepo;
    private final BackofficeAuditLogger audit;

    public BackofficeCardServiceImpl(
            CardDefinitionRepo cardDefinitionRepo,
            SignRepo signRepo,
            PlanetRepo planetRepo,
            PackDefinitionRepo packDefinitionRepo,
            BackofficeAuditLogger audit) {
        this.cardDefinitionRepo = cardDefinitionRepo;
        this.signRepo = signRepo;
        this.planetRepo = planetRepo;
        this.packDefinitionRepo = packDefinitionRepo;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BackofficeCardDto> getAll() {
        return cardDefinitionRepo.findAll().stream()
                .map(BackofficeCardDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BackofficeCardDto getById(Long id) {
        return BackofficeCardDto.from(find(id));
    }

    @Override
    @Transactional
    public BackofficeCardDto create(BackofficeCardCreateDto request) {
        Target target = resolve(request.type(), request.house(), request.signId(), request.planetId(), null);
        CardDefinition card = new CardDefinition();
        apply(card, target, request.imgId());
        card.setNumber(request.number().trim());
        card.setActive(true);
        CardDefinition saved = cardDefinitionRepo.save(card);
        audit.record(Action.CREATE, Entity.CARD, saved.getId(), summary(saved));
        return BackofficeCardDto.from(saved);
    }

    @Override
    @Transactional
    public BackofficeCardDto update(Long id, BackofficeCardUpdateDto request) {
        CardDefinition card = find(id);

        // Tutti i controlli prima di toccare l'entità: con l'entità già modificata l'auto-flush di
        // Hibernate la scriverebbe prima delle query di controllo (che troverebbero due carte)
        Target target = resolve(request.type(), request.house(), request.signId(), request.planetId(), id);
        if (card.isActive() && changesIdentity(card, target)) {
            requireNotNeededByGame(card);
        }

        apply(card, target, request.imgId());
        if (request.number() != null && !request.number().isBlank()) {
            card.setNumber(request.number().trim());
        }
        CardDefinition saved = cardDefinitionRepo.save(card);
        audit.record(Action.UPDATE, Entity.CARD, id, summary(saved));
        return BackofficeCardDto.from(saved);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        CardDefinition card = find(id);
        if (!card.isActive()) {
            return;
        }
        requireNotNeededByGame(card);
        card.setActive(false);
        cardDefinitionRepo.save(card);
        audit.record(Action.DEACTIVATE, Entity.CARD, id, summary(card));
    }

    @Override
    @Transactional
    public BackofficeCardDto restore(Long id) {
        CardDefinition card = find(id);
        card.setActive(true);
        CardDefinition saved = cardDefinitionRepo.save(card);
        audit.record(Action.RESTORE, Entity.CARD, id, summary(saved));
        return BackofficeCardDto.from(saved);
    }

    private CardDefinition find(Long id) {
        return cardDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card definition not found"));
    }

    /** Dati della carta dopo la richiesta, già verificati (coerenza del tipo e unicità). */
    private record Target(CardType type, House house, Sign sign, Planet planet) {
    }

    /**
     * Controlla la richiesta e trova segno e pianeta.
     *
     * @param excludedCardId la carta che si sta modificando, da non contare come duplicato; {@code null} in creazione
     */
    private Target resolve(CardType type, House house, Long signId, Long planetId, Long excludedCardId) {
        Sign sign = signRepo.findById(signId)
                .orElseThrow(() -> new ResourceNotFoundException("Sign not found"));

        if (type == CardType.CREATURE) {
            if (house == null) {
                throw invalidCard("A creature card requires a house");
            }
            if (planetId == null) {
                throw invalidCard("A creature card requires a planet");
            }
            Planet planet = planetRepo.findById(planetId)
                    .orElseThrow(() -> new ResourceNotFoundException("Planet not found"));
            if (isTaken(cardDefinitionRepo.findByPlanetIdAndSignId(planetId, signId), excludedCardId)) {
                throw new ConflictException(ApiErrorCode.CARD_DEFINITION_ALREADY_EXISTS,
                        "A creature card already exists for this planet and sign");
            }
            return new Target(CardType.CREATURE, house, sign, planet);
        }
        if (type == CardType.ASCENDANT) {
            if (house != null || planetId != null) {
                throw invalidCard("An ascendant card cannot have a house or planet");
            }
            if (isTaken(cardDefinitionRepo.findBySignIdAndPlanetIsNull(signId), excludedCardId)) {
                throw new ConflictException(ApiErrorCode.CARD_DEFINITION_ALREADY_EXISTS,
                        "An ascendant card already exists for this sign");
            }
            return new Target(CardType.ASCENDANT, null, sign, null);
        }
        throw invalidCard("Unsupported card type");
    }

    private static boolean isTaken(Optional<CardDefinition> existing, Long excludedCardId) {
        return existing.isPresent() && !existing.get().getId().equals(excludedCardId);
    }

    /** Il codice stabile segue sempre l'identità della carta (tipo, pianeta, segno, Casa). */
    private static void apply(CardDefinition card, Target target, String imgId) {
        card.setCode(CardDefinition.codeOf(target.type(), target.house(), target.sign(), target.planet()));
        card.setType(target.type());
        card.setHouse(target.house());
        card.setSign(target.sign());
        card.setPlanet(target.planet());
        card.setImgId(imgId.trim());
    }

    /** Vero se la modifica cambia la carta (tipo, segno o pianeta), non solo immagine o casa. */
    private static boolean changesIdentity(CardDefinition card, Target target) {
        return card.getType() != target.type()
                || !Objects.equals(card.getSign().getId(), target.sign().getId())
                || !Objects.equals(
                        card.getPlanet() == null ? null : card.getPlanet().getId(),
                        target.planet() == null ? null : target.planet().getId());
    }

    /**
     * Carte senza le quali il gioco si rompe: la carta del Sole (account nuovi), il Cielo di Ermes
     * (allenamento), l'ultimo Ascendente attivo (account nuovi) e l'ultima carta attiva di una rarità
     * che un pacchetto in vendita può far uscire (acquisti).
     */
    private void requireNotNeededByGame(CardDefinition card) {
        if (card.getType() == CardType.CREATURE && SUN_PLANET_NAME.equals(card.getPlanet().getName())) {
            throw requiredByGame("Sun cards are given to every new account");
        }
        if (TrainingService.isErmesCard(card)) {
            throw requiredByGame("The card belongs to Ermes' training deck");
        }

        CardRarity rarity = CardRarity.of(card);
        long othersWithSameRarity = cardDefinitionRepo.findByActiveTrue().stream()
                .filter(other -> !other.getId().equals(card.getId()))
                .filter(other -> CardRarity.of(other) == rarity)
                .count();
        if (othersWithSameRarity > 0) {
            return;
        }
        if (card.getType() == CardType.ASCENDANT) {
            throw requiredByGame("At least one active ascendant is needed for new accounts");
        }
        for (PackDefinition pack : packDefinitionRepo.findByActiveTrueOrderBySortOrderAsc()) {
            if (BackofficePackServiceImpl.reachableRarities(pack).contains(rarity)) {
                throw requiredByGame("Last active " + rarity + " card of pack " + pack.getCode());
            }
        }
    }

    private static ConflictException requiredByGame(String message) {
        return new ConflictException(ApiErrorCode.CARD_REQUIRED_BY_GAME, message);
    }

    private static ConflictException invalidCard(String message) {
        return new ConflictException(ApiErrorCode.INVALID_CARD_DEFINITION, message);
    }

    private static String summary(CardDefinition card) {
        return "code=%s number=%s type=%s sign=%s planet=%s house=%s imgId=%s active=%s".formatted(
                card.getCode(),
                card.getNumber(),
                card.getType(),
                card.getSign().getName(),
                card.getPlanet() == null ? "-" : card.getPlanet().getName(),
                card.getHouse() == null ? "-" : card.getHouse(),
                card.getImgId(),
                card.isActive());
    }
}
