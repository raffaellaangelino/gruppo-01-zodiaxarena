package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.backoffice.BackofficeCardCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardDto;
import com.l9_anagrams.dto.backoffice.BackofficeCardUpdateDto;

public interface BackofficeCardService {
    List<BackofficeCardDto> getAll();
    BackofficeCardDto getById(Long id);
    BackofficeCardDto create(BackofficeCardCreateDto request);
    BackofficeCardDto update(Long id, BackofficeCardUpdateDto request);
    void softDelete(Long id);
    BackofficeCardDto restore(Long id);
}
