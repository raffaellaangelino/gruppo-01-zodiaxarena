package com.l9_anagrams.repo;

/** Pianeta e segno di una carta posseduta; {@code planetId} è {@code null} per gli Ascendenti. */
public record OwnedPlanetSign(Long planetId, Long signId) {
}
