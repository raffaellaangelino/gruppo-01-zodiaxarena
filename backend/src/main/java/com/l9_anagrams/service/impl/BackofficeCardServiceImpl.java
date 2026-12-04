package com.l9_anagrams.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.backoffice.BackofficeCardCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardUpdateDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PlanetRepo;
import com.l9_anagrams.repo.SignRepo;
import com.l9_anagrams.service.BackofficeCardService;

@Service
public class BackofficeCardServiceImpl implements BackofficeCardService {

    private final CardDefinitionRepo cardDefinitionRepo;
    private final SignRepo signRepo;
    private final PlanetRepo planetRepo;

    public BackofficeCardServiceImpl(
            CardDefinitionRepo cardDefinitionRepo,
            SignRepo signRepo,
            PlanetRepo planetRepo) {
        this.cardDefinitionRepo = cardDefinitionRepo;
        this.signRepo = signRepo;
        this.planetRepo = planetRepo;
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
        return cardDefinitionRepo.findById(id)
                .map(BackofficeCardDto::from)
                .orElseThrow(() -> new ResourceNotFoundException("Card definition not found"));
    }

    @Override
    @Transactional
    public BackofficeCardDto create(BackofficeCardCreateDto request) {
        CardDefinition card = new CardDefinition();
        applyRequest(card, request.type(), request.house(), request.signId(), request.planetId(), request.imgId(), null);
        card.setActive(true);
        return BackofficeCardDto.from(cardDefinitionRepo.save(card));
    }

    @Override
    @Transactional
    public BackofficeCardDto update(Long id, BackofficeCardUpdateDto request) {
        CardDefinition card = cardDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card definition not found"));

        applyRequest(card, request.type(), request.house(), request.signId(), request.planetId(), request.imgId(), id);
        return BackofficeCardDto.from(cardDefinitionRepo.save(card));
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        CardDefinition card = cardDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card definition not found"));
        card.setActive(false);
        cardDefinitionRepo.save(card);
    }

    @Override
    @Transactional
    public BackofficeCardDto restore(Long id) {
        CardDefinition card = cardDefinitionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card definition not found"));
        card.setActive(true);
        return BackofficeCardDto.from(cardDefinitionRepo.save(card));
    }

    private void applyRequest(
            CardDefinition card,
            CardType type,
            com.l9_anagrams.enums.House house,
            Long signId,
            Long planetId,
            String imgId,
            Long excludedCardId) {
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

            card.setType(CardType.CREATURE);
            card.setHouse(house);
            card.setSign(sign);
            card.setPlanet(planet);

            java.util.Optional<CardDefinition> existing = cardDefinitionRepo
                    .findByPlanetIdAndSignId(planetId, signId);
            if (existing.isPresent() && !existing.get().getId().equals(excludedCardId)) {
                throw new ConflictException(ApiErrorCode.CARD_DEFINITION_ALREADY_EXISTS,
                        "A creature card already exists for this planet and sign");
            }
        } else if (type == CardType.ASCENDANT) {
            if (house != null || planetId != null) {
                throw invalidCard("An ascendant card cannot have a house or planet");
            }

            java.util.Optional<CardDefinition> existing = cardDefinitionRepo
                    .findBySignIdAndPlanetIsNull(signId);
            if (existing.isPresent() && !existing.get().getId().equals(excludedCardId)) {
                throw new ConflictException(ApiErrorCode.CARD_DEFINITION_ALREADY_EXISTS,
                        "An ascendant card already exists for this sign");
            }

            card.setType(CardType.ASCENDANT);
            card.setHouse(null);
            card.setSign(sign);
            card.setPlanet(null);
        } else {
            throw invalidCard("Unsupported card type");
        }

        card.setImgId(imgId.trim());
    }

    private ConflictException invalidCard(String message) {
        return new ConflictException(ApiErrorCode.INVALID_CARD_DEFINITION, message);
    }
}
