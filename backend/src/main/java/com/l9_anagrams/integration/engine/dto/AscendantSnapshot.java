package com.l9_anagrams.integration.engine.dto;

import java.util.Objects;

/** L'Ascendente da inviare all'engine: conta solo il segno. */
public record AscendantSnapshot(SignSnapshot sign) {
	public AscendantSnapshot {
		Objects.requireNonNull(sign, "Ascendant sign is required");
	}
}