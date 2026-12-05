package com.l9_anagrams.service;

import java.util.List;

import com.l9_anagrams.dto.backoffice.BackofficePackCreateDto;
import com.l9_anagrams.dto.backoffice.BackofficePackDto;
import com.l9_anagrams.dto.backoffice.BackofficePackUpdateDto;

public interface BackofficePackService {
    List<BackofficePackDto> getAll();
    BackofficePackDto getById(Long id);
    BackofficePackDto create(BackofficePackCreateDto request);
    BackofficePackDto update(Long id, BackofficePackUpdateDto request);
    void retire(Long id);
    BackofficePackDto restore(Long id);
    void delete(Long id);
}
