package com.l9_anagrams.service.impl;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PackOpeningRepo;
import com.l9_anagrams.repo.PackSlotRepo;
import com.l9_anagrams.repo.PackStarOddsRepo;
import com.l9_anagrams.service.BackofficePackService;

@Service
public class BackofficePackServiceImpl implements BackofficePackService {

    private final PackDefinitionRepo packDefinitionRepo;
    private final PackSlotRepo packSlotRepo;
    private final PackStarOddsRepo packStarOddsRepo;
    private final PackOpeningRepo packOpeningRepo;

    public BackofficePackServiceImpl(
            PackDefinitionRepo packDefinitionRepo,
            PackSlotRepo packSlotRepo,
            PackStarOddsRepo packStarOddsRepo,
            PackOpeningRepo packOpeningRepo) {
        this.packDefinitionRepo = packDefinitionRepo;
        this.packSlotRepo = packSlotRepo;
        this.packStarOddsRepo = packStarOddsRepo;
        this.packOpeningRepo = packOpeningRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BackofficePackDto> getAll() {
        return packDefinitionRepo.findAll().stream().map(BackofficePackDto::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BackofficePackDto getById(Long id) {
        return packDefinitionRepo.findById(id)
                .map(BackofficePackDto::from)
                .orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));
    }

    @Override
    @Transactional
    public BackofficePackDto create(BackofficePackCreateDto request) {
        String code = normalizeCode(request.code());
        if (packDefinitionRepo.existsByCode(code)) {
            throw new ConflictException(ApiErrorCode.CONFLICT, "Pack code already exists");
        }

        validateConfiguration(request.slots(), request.starOdds());

        PackDefinition pack = new PackDefinition();
        applyDefinition(pack, code, request.name(), request.role(), request.price(),
                request.purchaseLimit(), request.releasedAt(), request.active(), request.sortOrder());
        PackDefinition saved = packDefinitionRepo.save(pack);

        replaceConfiguration(saved, request.slots(), request.starOdds());
        return BackofficePackDto.from(saved);
    }

    @Override
    @Transactional
    public BackofficePackDto update(Long id, BackofficePackUpdateDto request) {
        PackDefinition pack = packDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));

        String code = normalizeCode(request.code());
        packDefinitionRepo.findByCode(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException(ApiErrorCode.CONFLICT, "Pack code already exists");
            }
        });

        validateConfiguration(request.slots(), request.starOdds());

        applyDefinition(pack, code, request.name(), request.role(), request.price(),
                request.purchaseLimit(), request.releasedAt(), request.active(), request.sortOrder());
        replaceConfiguration(pack, request.slots(), request.starOdds());

        return BackofficePackDto.from(packDefinitionRepo.save(pack));
    }

    @Override
    @Transactional
    public void retire(Long id) {
        PackDefinition pack = packDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));
        pack.setActive(false);
        packDefinitionRepo.save(pack);
    }

    @Override
    @Transactional
    public BackofficePackDto restore(Long id) {
        PackDefinition pack = packDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));
        pack.setActive(true);
        return BackofficePackDto.from(packDefinitionRepo.save(pack));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        PackDefinition pack = packDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));

        if (packOpeningRepo.existsByPackId(id)) {
            throw new ConflictException(ApiErrorCode.CONFLICT,
                    "Pack cannot be deleted because opening history exists; retire it instead");
        }

        packDefinitionRepo.delete(pack);
    }

    private void applyDefinition(
            PackDefinition pack,
            String code,
            String name,
            String role,
            int price,
            com.l9_anagrams.enums.PackPurchaseLimit purchaseLimit,
            java.time.Instant releasedAt,
            boolean active,
            int sortOrder) {
        pack.setCode(code);
        pack.setName(name);
        pack.setRole(role);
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

    private void validateConfiguration(
            List<BackofficePackSlotDto> slots,
            List<BackofficePackStarOddsDto> starOdds) {
        Set<Integer> slotNumbers = new HashSet<>();
        boolean hasStar = false;

        for (BackofficePackSlotDto slot : slots) {
            if (!slotNumbers.add(slot.slotNumber())) {
                throw new ConflictException(ApiErrorCode.CONFLICT, "Duplicate pack slot number");
            }
            if (slot.slotType() == PackSlotType.STAR) {
                hasStar = true;
            }
        }

        Set<CardRarity> rarities = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (BackofficePackStarOddsDto odds : starOdds) {
            if (!rarities.add(odds.rarity())) {
                throw new ConflictException(ApiErrorCode.CONFLICT, "Duplicate star rarity");
            }
            total = total.add(odds.probability().setScale(4));
        }

        if (hasStar && total.compareTo(BigDecimal.ONE) != 0) {
            throw new ConflictException(ApiErrorCode.CONFLICT, "Star odds must sum to 1.0000");
        }
        if (!hasStar && !starOdds.isEmpty()) {
            throw new ConflictException(ApiErrorCode.CONFLICT, "Star odds require a STAR slot");
        }
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
