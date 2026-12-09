package com.l9_anagrams.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

/**
 * Unica fonte del calendario lunare del gioco: lune piene, ciclo lunare (da una luna piena alla
 * successiva) e orologio usato da Fazione, negozio (limite Luna Piena) e Home.
 *
 * <p>
 * Le lune piene si calcolano con l'algoritmo di Jean Meeus (Astronomical Algorithms, 2ª ed.,
 * cap. 49): termini periodici e 14 correzioni planetarie, errore di pochi secondi rispetto
 * alle effemeridi. Il risultato è in Tempo Terrestre; per passare a UTC si toglie un ΔT fisso
 * di 69 secondi (valore degli anni 2020), arrotondando al secondo.
 */
@Component
public class LunarCalendar {

	private static final double SYNODIC_MONTH = 29.530588861;
	/** JDE della luna nuova di riferimento (k = 0, 6 gennaio 2000). */
	private static final double JDE_EPOCH = 2451550.09766;
	private static final double UNIX_EPOCH_JD = 2440587.5;
	private static final double DELTA_T_SECONDS = 69;

	private final Clock clock;

	public LunarCalendar(Clock clock) {
		this.clock = clock;
	}

	/** Istante corrente dell'orologio di gioco, spostabile con {@code zodiax.clock.offset}. */
	public Instant now() {
		return clock.instant();
	}

	/** Ciclo lunare in corso. */
	public LunarCycle currentCycle() {
		return cycleAt(now());
	}

	/** Ciclo lunare che contiene l'istante: {@code luna piena <= instant < luna piena successiva}. */
	public LunarCycle cycleAt(Instant instant) {
		double jd = instant.getEpochSecond() / 86400.0 + UNIX_EPOCH_JD;
		// stima del ciclo, poi correzione: le lune piene vere oscillano di ±14 ore intorno a quelle medie
		double k = Math.floor((jd - JDE_EPOCH) / SYNODIC_MONTH - 0.5) + 0.5;
		Instant start = fullMoon(k);
		while (start.isAfter(instant)) {
			k -= 1;
			start = fullMoon(k);
		}
		Instant end = fullMoon(k + 1);
		while (!end.isAfter(instant)) {
			k += 1;
			start = end;
			end = fullMoon(k + 1);
		}
		return new LunarCycle(start, end);
	}

	/**
	 * Istante UTC della luna piena numero {@code k} (Meeus, cap. 49).
	 *
	 * @param k {@code n + 0.5}: {@code 0.5} è la prima luna piena del 2000, i negativi vanno all'indietro
	 */
	static Instant fullMoon(double k) {
		double t = k / 1236.85;
		double t2 = t * t;
		double t3 = t2 * t;
		double t4 = t3 * t;

		double jde = JDE_EPOCH + SYNODIC_MONTH * k + 0.00015437 * t2 - 0.000000150 * t3 + 0.00000000073 * t4;

		double e = 1 - 0.002516 * t - 0.0000074 * t2;
		double m = rad(2.5534 + 29.10535670 * k - 0.0000014 * t2 - 0.00000011 * t3);
		double mp = rad(201.5643 + 385.81693528 * k + 0.0107582 * t2 + 0.00001238 * t3 - 0.000000058 * t4);
		double f = rad(160.7108 + 390.67050284 * k - 0.0016118 * t2 - 0.00000227 * t3 + 0.000000011 * t4);
		double omega = rad(124.7746 - 1.56375588 * k + 0.0020672 * t2 + 0.00000215 * t3);

		double correction = -0.40614 * Math.sin(mp)
				+ 0.17302 * e * Math.sin(m)
				+ 0.01614 * Math.sin(2 * mp)
				+ 0.01043 * Math.sin(2 * f)
				+ 0.00734 * e * Math.sin(mp - m)
				- 0.00515 * e * Math.sin(mp + m)
				+ 0.00209 * e * e * Math.sin(2 * m)
				- 0.00111 * Math.sin(mp - 2 * f)
				- 0.00057 * Math.sin(mp + 2 * f)
				+ 0.00056 * e * Math.sin(2 * mp + m)
				- 0.00042 * Math.sin(3 * mp)
				+ 0.00042 * e * Math.sin(m + 2 * f)
				+ 0.00038 * e * Math.sin(m - 2 * f)
				- 0.00024 * e * Math.sin(2 * mp - m)
				- 0.00017 * Math.sin(omega)
				- 0.00007 * Math.sin(mp + 2 * m)
				+ 0.00004 * Math.sin(2 * mp - 2 * f)
				+ 0.00004 * Math.sin(3 * m)
				+ 0.00003 * Math.sin(mp + m - 2 * f)
				+ 0.00003 * Math.sin(2 * mp + 2 * f)
				- 0.00003 * Math.sin(mp + m + 2 * f)
				+ 0.00003 * Math.sin(mp - m + 2 * f)
				- 0.00002 * Math.sin(mp - m - 2 * f)
				- 0.00002 * Math.sin(3 * mp + m)
				+ 0.00002 * Math.sin(4 * mp);

		double planetary = 0.000325 * Math.sin(rad(299.77 + 0.107408 * k - 0.009173 * t2))
				+ 0.000165 * Math.sin(rad(251.88 + 0.016321 * k))
				+ 0.000164 * Math.sin(rad(251.83 + 26.651886 * k))
				+ 0.000126 * Math.sin(rad(349.42 + 36.412478 * k))
				+ 0.000110 * Math.sin(rad(84.66 + 18.206239 * k))
				+ 0.000062 * Math.sin(rad(141.74 + 53.303771 * k))
				+ 0.000060 * Math.sin(rad(207.14 + 2.453732 * k))
				+ 0.000056 * Math.sin(rad(154.84 + 7.306860 * k))
				+ 0.000047 * Math.sin(rad(34.52 + 27.261239 * k))
				+ 0.000042 * Math.sin(rad(207.19 + 0.121824 * k))
				+ 0.000040 * Math.sin(rad(291.34 + 1.844379 * k))
				+ 0.000037 * Math.sin(rad(161.72 + 24.198154 * k))
				+ 0.000035 * Math.sin(rad(239.56 + 25.513099 * k))
				+ 0.000023 * Math.sin(rad(331.55 + 3.592518 * k));

		double jdeTotal = jde + correction + planetary;
		double epochSeconds = (jdeTotal - UNIX_EPOCH_JD) * 86400.0 - DELTA_T_SECONDS;
		return Instant.ofEpochSecond(Math.round(epochSeconds)).truncatedTo(ChronoUnit.SECONDS);
	}

	private static double rad(double degrees) {
		return Math.toRadians(degrees % 360);
	}
}
