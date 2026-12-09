package com.l9_anagrams.dto;

/**
 * Doppioni che il riciclo accetterebbe adesso.
 *
 * @param recycleValue crediti che darebbero, riciclati tutti
 */
public record CollectionDuplicatesDto(
        int copies,
        long recycleValue) {
}
