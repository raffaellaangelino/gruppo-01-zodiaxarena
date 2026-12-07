package com.l9_anagrams.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.backoffice.BackofficePackCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficePackDto;
import com.l9_anagrams.dto.backoffice.BackofficePackSlotDto;
import com.l9_anagrams.dto.backoffice.BackofficePackStarOddsDto;
import com.l9_anagrams.dto.backoffice.BackofficePackUpdateDto;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.entity.PackSlot;
import com.l9_anagrams.entity.PackStarOdds;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.PackPurchaseLimit;
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PackOpeningRepo;
import com.l9_anagrams.repo.PackSlotRepo;
import com.l9_anagrams.repo.PackStarOddsRepo;
import com.l9_anagrams.service.BackofficeAuditLogger;
import com.l9_anagrams.service.BackofficeAuditLogger.Action;
import com.l9_anagrams.service.BackofficeAuditLogger.Entity;
import com.l9_anagrams.service.BackofficePackService;

/** Implementa {@link BackofficePackService}. */
@Service
public class BackofficePackServiceImpl implements BackofficePackService {

    private final PackDefinitionRepo packDefinitionRepo;
    private final PackSlotRepo packSlotRepo;
    private final PackStarOddsRepo packStarOddsRepo;
    private final PackOpeningRepo packOpeningRepo;
    private final CardDefinitionRepo cardDefinitionRepo;
    private final BackofficeAuditLogger audit;

    public BackofficePackServiceImpl(
            PackDefinitionRepo packDefinitionRepo,
            PackSlotRepo packSlotRepo,
            PackStarOddsRepo packStarOddsRepo,
            PackOpeningRepo packOpeningRepo,
            CardDefinitionRepo cardDefinitionRepo,
            BackofficeAuditLogger audit) {
        this.packDefinitionRepo = packDefinitionRepo;
        this.packSlotRepo = packSlotRepo;
        this.packStarOddsRepo = packStarOddsRepo;
        this.packOpeningRepo = packOpeningRepo;
        this.cardDefinitionRepo = cardDefinitionRepo;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BackofficePackDto> getAll() {
        return packDefinitionRepo.findAll().stream().map(BackofficePackDto::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BackofficePackDto getById(Long id) {
        return BackofficePackDto.from(find(id));
    }

    @Override
    @Transactional
    public BackofficePackDto create(BackofficePackCreateDto request) {
        String code = normalizeCode(request.code());
        if (packDefinitionRepo.existsByCode(code)) {
            throw codeTaken();
        }

        validateConfiguration(request.slots(), request.starOdds());

        PackDefinition pack = new PackDefinition();
        applyDefinition(pack, code, request.name(), request.role(), request.price(),
                request.purchaseLimit(), request.releasedAt(), request.active(), request.sortOrder());
        PackDefinition saved = packDefinitionRepo.save(pack);

        replaceConfiguration(saved, request.slots(), request.starOdds());
        audit.record(Action.CREATE, Entity.PACK, saved.getId(), summary(saved));
        return BackofficePackDto.from(saved);
    }

    @Override
    @Transactional
    public BackofficePackDto update(Long id, BackofficePackUpdateDto request) {
        PackDefinition pack = find(id);

        String code = normalizeCode(request.code());
        packDefinitionRepo.findByCode(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw codeTaken();
            }
        });

        validateConfiguration(request.slots(), request.starOdds());

        applyDefinition(pack, code, request.name(), request.role(), request.price(),
                request.purchaseLimit(), request.releasedAt(), request.active(), request.sortOrder());
        replaceConfiguration(pack, request.slots(), request.starOdds());

        PackDefinition saved = packDefinitionRepo.save(pack);
        audit.record(Action.UPDATE, Entity.PACK, saved.getId(), summary(saved));
        return BackofficePackDto.from(saved);
    }

    @Override
    @Transactional
    public void retire(Long id) {
        PackDefinition pack = find(id);
        pack.setActive(false);
        packDefinitionRepo.save(pack);
        audit.record(Action.RETIRE, Entity.PACK, id, "code=" + pack.getCode());
    }

    @Override
    @Transactional
    public BackofficePackDto restore(Long id) {
        PackDefinition pack = find(id);
        // Nel frattempo il catalogo può essere cambiato: un pacchetto si rimette in vendita solo se è pescabile
        requireDrawableRarities(reachableRarities(pack));
        pack.setActive(true);
        PackDefinition saved = packDefinitionRepo.save(pack);
        audit.record(Action.RESTORE, Entity.PACK, id, "code=" + pack.getCode());
        return BackofficePackDto.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        PackDefinition pack = find(id);

        if (packOpeningRepo.existsByPackId(id)) {
            throw new ConflictException(ApiErrorCode.CONFLICT,
                    "Pack cannot be deleted because opening history exists; retire it instead");
        }

        // Slot e probabilità puntano al pacchetto (FK senza cascade): vanno cancellati prima
        packSlotRepo.deleteAll(packSlotRepo.findByPackIdOrderBySlotNumberAsc(id));
        packStarOddsRepo.deleteAll(packStarOddsRepo.findByPackId(id));
        packSlotRepo.flush();
        packDefinitionRepo.delete(pack);
        audit.record(Action.DELETE, Entity.PACK, id, "code=" + pack.getCode());
    }

    private PackDefinition find(Long id) {
        return packDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));
    }

    private void applyDefinition(
            PackDefinition pack,
            String code,
            String name,
            String role,
            int price,
            PackPurchaseLimit purchaseLimit,
            Instant releasedAt,
            boolean active,
            int sortOrder) {
        pack.setCode(code);
        pack.setName(name.trim());
        pack.setRole(role == null || role.isBlank() ? null : role.trim());
        pack.setPrice(price);
        pack.setPurchaseLimit(purchaseLimit);
        pack.setReleasedAt(releasedAt);
        pack.setActive(active);
        pack.setSortOrder(sortOrder);
    }

    private void replaceConfiguration(
            PackDefinition pack,
            List<BackofficePackSlotDto> slots,
            List<BackofficePackStarOddsDto> starOdds) {
        packSlotRepo.deleteAll(packSlotRepo.findByPackIdOrderBySlotNumberAsc(pack.getId()));
        packStarOddsRepo.deleteAll(packStarOddsRepo.findByPackId(pack.getId()));
        // Hibernate esegue gli INSERT prima dei DELETE: senza flush i nuovi slot e le nuove
        // probabilità violano i vincoli unici (pack_id, slot_number) e (pack_id, rarity)
        packSlotRepo.flush();

        for (BackofficePackSlotDto slotDto : slots) {
            PackSlot slot = new PackSlot();
            slot.setPack(pack);
            slot.setSlotNumber(slotDto.slotNumber());
            slot.setSlotType(slotDto.slotType());
            packSlotRepo.save(slot);
        }

        for (BackofficePackStarOddsDto oddsDto : starOdds) {
            PackStarOdds odds = new PackStarOdds();
            odds.setPack(pack);
            odds.setRarity(oddsDto.rarity());
            odds.setProbability(oddsDto.probability().setScale(4));
            packStarOddsRepo.save(odds);
        }

        pack.setSlots(packSlotRepo.findByPackIdOrderBySlotNumberAsc(pack.getId()));
        pack.setStarOdds(packStarOddsRepo.findByPackId(pack.getId()));
    }

    /**
     * Una configurazione non valida non deve arrivare al Negozio: probabilità della Stella che non
     * sommano a 1 o rarità senza carte attive farebbero fallire (o falsare) l'acquisto.
     */
    private void validateConfiguration(
            List<BackofficePackSlotDto> slots,
            List<BackofficePackStarOddsDto> starOdds) {
        Set<Integer> slotNumbers = new HashSet<>();
        boolean hasStar = false;

        for (BackofficePackSlotDto slot : slots) {
            if (!slotNumbers.add(slot.slotNumber())) {
                throw invalidConfiguration("Duplicate pack slot number " + slot.slotNumber());
            }
            if (slot.slotType() == PackSlotType.STAR) {
                hasStar = true;
            }
        }

        Set<CardRarity> rarities = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (BackofficePackStarOddsDto odds : starOdds) {
            if (!rarities.add(odds.rarity())) {
                throw invalidConfiguration("Duplicate star rarity " + odds.rarity());
            }
            total = total.add(odds.probability());
        }

        if (hasStar && total.compareTo(BigDecimal.ONE) != 0) {
            throw invalidConfiguration("Star odds must sum to 1.0000");
        }
        if (!hasStar && !starOdds.isEmpty()) {
            throw invalidConfiguration("Star odds require a STAR slot");
        }

        requireDrawableRarities(reachableRarities(
                slots.stream().map(BackofficePackSlotDto::slotType).toList(),
                starOdds.stream()
                        .filter(odds -> odds.probability().signum() > 0)
                        .map(BackofficePackStarOddsDto::rarity)
                        .toList()));
    }

    /** Rarità che un pacchetto salvato può far uscire (usato anche dal backoffice delle carte). */
    static Set<CardRarity> reachableRarities(PackDefinition pack) {
        return reachableRarities(
                pack.getSlots().stream().map(PackSlot::getSlotType).toList(),
                pack.getStarOdds().stream()
                        .filter(odds -> odds.getProbability().signum() > 0)
                        .map(PackStarOdds::getRarity)
                        .toList());
    }

    /** Rarità che il pacchetto può far uscire: quelle fisse degli slot e quelle della Stella con probabilità > 0. */
    private static Set<CardRarity> reachableRarities(List<PackSlotType> slotTypes, List<CardRarity> starRarities) {
        Set<CardRarity> reachable = EnumSet.noneOf(CardRarity.class);
        boolean hasStar = false;
        for (PackSlotType type : slotTypes) {
            if (type.isStar()) {
                hasStar = true;
            } else {
                reachable.add(type.fixedRarity());
            }
        }
        if (hasStar) {
            reachable.addAll(starRarities);
        }
        return reachable;
    }

    /** Ogni rarità raggiungibile deve avere almeno una carta attiva, altrimenti il pescaggio fallisce. */
    private void requireDrawableRarities(Set<CardRarity> reachable) {
        Set<CardRarity> available = cardDefinitionRepo.findByActiveTrue().stream()
                .map(CardRarity::of)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(CardRarity.class)));
        Set<CardRarity> missing = EnumSet.noneOf(CardRarity.class);
        missing.addAll(reachable);
        missing.removeAll(available);
        if (!missing.isEmpty()) {
            throw invalidConfiguration("No active cards for rarity " + missing);
        }
    }

    private static ConflictException invalidConfiguration(String message) {
        return new ConflictException(ApiErrorCode.INVALID_PACK_CONFIGURATION, message);
    }

    private static ConflictException codeTaken() {
        return new ConflictException(ApiErrorCode.PACK_CODE_TAKEN, "Pack code already exists");
    }

    private static String summary(PackDefinition pack) {
        return "code=%s price=%d active=%s limit=%s slots=%s starOdds=%s".formatted(
                pack.getCode(),
                pack.getPrice(),
                pack.isActive(),
                pack.getPurchaseLimit(),
                pack.getSlots().stream().map(slot -> slot.getSlotNumber() + ":" + slot.getSlotType()).toList(),
                pack.getStarOdds().stream().map(odds -> odds.getRarity() + "=" + odds.getProbability()).toList());
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
