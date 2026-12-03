package com.l9_anagrams.service;

import java.time.Duration;
import java.time.Instant;

/**
 * Un ciclo lunare: dalla luna piena (start, incluso) alla successiva (end, escluso).
 * La finestra di cambio Fazione dura 72 ore dall'istante della luna piena (regolamento §Fazione).
 */
public record LunarCycle(Instant start, Instant end) {

	public static final Duration FACTION_WINDOW = Duration.ofHours(72);

	public boolean contains(Instant instant) {
		return !instant.isBefore(start) && instant.isBefore(end);
	}

	/** Fine della finestra di cambio Fazione del ciclo (esclusa). */
	public Instant factionWindowEnd() {
		return start.plus(FACTION_WINDOW);
	}

	/** Finestra aperta: start ≤ instant < start + 72h. */
	public boolean isFactionWindowOpen(Instant instant) {
		return !instant.isBefore(start) && instant.isBefore(factionWindowEnd());
	}
}
