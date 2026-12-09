package com.l9_anagrams.enums;

/**
 * Periodo di una missione, nella zona di {@code zodiax.rewards.zone}.
 *
 * <p>
 * Il giorno parte da mezzanotte, la settimana da lunedì, il mese dal giorno 1.
 */
public enum MissionPeriod {
	DAILY,
	WEEKLY,
	/** Missione speciale settimanale: in più dà l'Ascendente della stagione (una volta per stagione). */
	SPECIAL_WEEKLY,
	/** Evento mensile. */
	MONTHLY
}
