package com.l9_anagrams.auth.dto;

/** @param code {@code INVALID_FORMAT} o {@code TAKEN} se non disponibile, altrimenti {@code null} */
public record NicknameAvailabilityResponseDto(boolean available, String code) {
}