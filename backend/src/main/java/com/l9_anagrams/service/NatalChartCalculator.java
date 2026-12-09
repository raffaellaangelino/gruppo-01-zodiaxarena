package com.l9_anagrams.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Segni dei pianeti alla nascita per il mazzo natale.
 *
 * <p>
 * Longitudine eclittica geocentrica riferita all'equinozio della data (zodiaco tropicale), con gli
 * elementi orbitali e le perturbazioni principali di Paul Schlyter ("How to compute planetary
 * positions", derivato da Meeus). L'errore è di qualche minuto d'arco: per il segno (30°) basta,
 * salvo un pianeta a pochi minuti dal confine tra due segni.
 *
 * <p>
 * L'ora si legge in Europe/Rome (con l'ora legale storica); senza ora si usa mezzogiorno. Il Sole
 * non si calcola qui: il mazzo natale usa il segno solare registrato dal giocatore.
 */
@Component
public class NatalChartCalculator {
	public static final ZoneId BIRTH_ZONE = ZoneId.of("Europe/Rome");
	public static final LocalTime DEFAULT_TIME = LocalTime.NOON;

	/** Nomi come in {@code sign.name}, da 0° (Ariete) a 330° (Pesci). */
	static final List<String> SIGNS = List.of(
			"Ariete", "Toro", "Gemelli", "Cancro", "Leone", "Vergine",
			"Bilancia", "Scorpione", "Sagittario", "Capricorno", "Acquario", "Pesci");

	/** Pianeti calcolati, con i nomi di {@code planet.name}. */
	public static final List<String> PLANETS = List.of("Luna", "Mercurio", "Venere", "Marte", "Giove", "Saturno");

	private static final double UNIX_EPOCH_JD = 2440587.5;
	/** Giorno 0 di Schlyter: 31/12/1999 0:00 UT. */
	private static final double SCHLYTER_EPOCH_JD = 2451543.5;

	/**
	 * Segno di ogni pianeta di {@link #PLANETS} alla nascita.
	 *
	 * @param birthTime ora locale ({@code Europe/Rome}), {@code null} se non si conosce: si usa mezzogiorno
	 * @return per ogni pianeta di {@link #PLANETS}, nell'ordine, il nome del segno
	 * @throws IllegalArgumentException se manca la data di nascita
	 */
	public Map<String, String> planetSigns(LocalDate birthDate, LocalTime birthTime) {
		if (birthDate == null) {
			throw new IllegalArgumentException("Birth date is required");
		}
		Instant instant = birthDate.atTime(birthTime == null ? DEFAULT_TIME : birthTime)
				.atZone(BIRTH_ZONE)
				.toInstant();
		Map<String, Double> longitudes = longitudes(instant);
		Map<String, String> signs = new LinkedHashMap<>();
		for (String planet : PLANETS) {
			signs.put(planet, signOf(longitudes.get(planet)));
		}
		return signs;
	}

	/** Longitudini geocentriche in gradi, in {@code [0, 360)}, di Sole, Luna e dei 5 pianeti all'istante dato. */
	static Map<String, Double> longitudes(Instant instant) {
		double d = instant.toEpochMilli() / 86_400_000.0 + UNIX_EPOCH_JD - SCHLYTER_EPOCH_JD;

		Orbit sun = new Orbit(0, 0, 282.9404 + 4.70935e-5 * d, 1.0, 0.016709 - 1.151e-9 * d,
				356.0470 + 0.9856002585 * d);
		Orbit moon = new Orbit(125.1228 - 0.0529538083 * d, 5.1454, 318.0634 + 0.1643573223 * d, 60.2666, 0.054900,
				115.3654 + 13.0649929509 * d);
		Orbit mercury = new Orbit(48.3313 + 3.24587e-5 * d, 7.0047 + 5.00e-8 * d, 29.1241 + 1.01444e-5 * d, 0.387098,
				0.205635 + 5.59e-10 * d, 168.6562 + 4.0923344368 * d);
		Orbit venus = new Orbit(76.6799 + 2.46590e-5 * d, 3.3946 + 2.75e-8 * d, 54.8910 + 1.38374e-5 * d, 0.723330,
				0.006773 - 1.302e-9 * d, 48.0052 + 1.6021302244 * d);
		Orbit mars = new Orbit(49.5574 + 2.11081e-5 * d, 1.8497 - 1.78e-8 * d, 286.5016 + 2.92961e-5 * d, 1.523688,
				0.093405 + 2.516e-9 * d, 18.6021 + 0.5240207766 * d);
		Orbit jupiter = new Orbit(100.4542 + 2.76854e-5 * d, 1.3030 - 1.557e-7 * d, 273.8777 + 1.64505e-5 * d, 5.20256,
				0.048498 + 4.469e-9 * d, 19.8950 + 0.0830853001 * d);
		Orbit saturn = new Orbit(113.6634 + 2.38980e-5 * d, 2.4886 - 1.081e-7 * d, 339.3939 + 2.97661e-5 * d, 9.55475,
				0.055546 - 9.499e-9 * d, 316.9670 + 0.0334442282 * d);

		// Sole: orbita della Terra vista da qui (N = i = 0)
		double[] sunPos = sun.position();
		double sunLon = norm(Math.toDegrees(Math.atan2(sunPos[1], sunPos[0])));
		// Posizione geocentrica del Sole = -(posizione eliocentrica della Terra)
		double xs = sunPos[0];
		double ys = sunPos[1];

		Map<String, Double> result = new LinkedHashMap<>();
		result.put("Sole", sunLon);
		result.put("Luna", norm(lonOf(moon.position()) + moonPerturbation(sun, moon)));

		double mj = jupiter.meanAnomaly();
		double ms = saturn.meanAnomaly();
		result.put("Mercurio", geocentric(mercury.position(), 0, xs, ys));
		result.put("Venere", geocentric(venus.position(), 0, xs, ys));
		result.put("Marte", geocentric(mars.position(), 0, xs, ys));
		result.put("Giove", geocentric(jupiter.position(), jupiterPerturbation(mj, ms), xs, ys));
		result.put("Saturno", geocentric(saturn.position(), saturnPerturbation(mj, ms), xs, ys));
		return result;
	}

	static String signOf(double longitude) {
		return SIGNS.get((int) Math.floor(norm(longitude) / 30.0) % 12);
	}

	/** Da eliocentrico (con correzione di longitudine) a geocentrico, sommando la posizione del Sole. */
	private static double geocentric(double[] helio, double lonCorrection, double xs, double ys) {
		double r = Math.hypot(helio[0], helio[1]);
		double lon = Math.toRadians(lonOf(helio) + lonCorrection);
		double xg = r * Math.cos(lon) + xs;
		double yg = r * Math.sin(lon) + ys;
		return norm(Math.toDegrees(Math.atan2(yg, xg)));
	}

	/** Principali perturbazioni della Luna in longitudine, in gradi (Schlyter). */
	private static double moonPerturbation(Orbit sun, Orbit moon) {
		double msun = sun.meanAnomaly();
		double mm = moon.meanAnomaly();
		double ls = msun + sun.w();
		double lm = mm + moon.w() + moon.n();
		double dd = lm - ls;
		double f = lm - moon.n();
		return -1.274 * sin(mm - 2 * dd)
				+ 0.658 * sin(2 * dd)
				- 0.186 * sin(msun)
				- 0.059 * sin(2 * mm - 2 * dd)
				- 0.057 * sin(mm - 2 * dd + msun)
				+ 0.053 * sin(mm + 2 * dd)
				+ 0.046 * sin(2 * dd - msun)
				+ 0.041 * sin(mm - msun)
				- 0.035 * sin(dd)
				- 0.031 * sin(mm + msun)
				- 0.015 * sin(2 * f - 2 * dd)
				+ 0.011 * sin(mm - 4 * dd);
	}

	/** Perturbazioni di Giove dovute a Saturno, in gradi (Schlyter). */
	private static double jupiterPerturbation(double mj, double ms) {
		return -0.332 * sin(2 * mj - 5 * ms - 67.6)
				- 0.056 * sin(2 * mj - 2 * ms + 21)
				+ 0.042 * sin(3 * mj - 5 * ms + 21)
				- 0.036 * sin(mj - 2 * ms)
				+ 0.022 * cos(mj - ms)
				+ 0.023 * sin(2 * mj - 3 * ms + 52)
				- 0.016 * sin(mj - 5 * ms - 69);
	}

	/** Perturbazioni di Saturno dovute a Giove, in gradi (Schlyter). */
	private static double saturnPerturbation(double mj, double ms) {
		return 0.812 * sin(2 * mj - 5 * ms - 67.6)
				- 0.229 * cos(2 * mj - 4 * ms - 2)
				+ 0.119 * sin(mj - 2 * ms - 3)
				+ 0.046 * sin(2 * mj - 6 * ms - 69)
				+ 0.014 * sin(mj - 3 * ms + 32);
	}

	private static double lonOf(double[] position) {
		return norm(Math.toDegrees(Math.atan2(position[1], position[0])));
	}

	private static double sin(double degrees) {
		return Math.sin(Math.toRadians(degrees));
	}

	private static double cos(double degrees) {
		return Math.cos(Math.toRadians(degrees));
	}

	static double norm(double degrees) {
		double value = degrees % 360.0;
		return value < 0 ? value + 360.0 : value;
	}

	/**
	 * Elementi orbitali di Schlyter.
	 *
	 * @param n nodo ascendente, in gradi
	 * @param i inclinazione, in gradi
	 * @param w argomento del perielio, in gradi
	 * @param a semiasse maggiore, in UA (raggi terrestri per la Luna)
	 * @param e eccentricità
	 * @param m anomalia media, in gradi
	 */
	private record Orbit(double n, double i, double w, double a, double e, double m) {
		double meanAnomaly() {
			return norm(m);
		}

		/** Coordinate eclittiche rettangolari {@code {x, y, z}} rispetto al corpo centrale; risolve Keplero con Newton. */
		double[] position() {
			double mRad = Math.toRadians(norm(m));
			double ecc = Math.toRadians(norm(m) + Math.toDegrees(e * Math.sin(mRad) * (1 + e * Math.cos(mRad))));
			for (int k = 0; k < 10; k++) {
				double delta = (ecc - e * Math.sin(ecc) - mRad) / (1 - e * Math.cos(ecc));
				ecc -= delta;
				if (Math.abs(delta) < 1e-10) {
					break;
				}
			}
			double xv = a * (Math.cos(ecc) - e);
			double yv = a * Math.sqrt(1 - e * e) * Math.sin(ecc);
			double v = Math.atan2(yv, xv);
			double r = Math.hypot(xv, yv);

			double nRad = Math.toRadians(n);
			double iRad = Math.toRadians(i);
			double vw = v + Math.toRadians(w);
			double x = r * (Math.cos(nRad) * Math.cos(vw) - Math.sin(nRad) * Math.sin(vw) * Math.cos(iRad));
			double y = r * (Math.sin(nRad) * Math.cos(vw) + Math.cos(nRad) * Math.sin(vw) * Math.cos(iRad));
			double z = r * Math.sin(vw) * Math.sin(iRad);
			return new double[] { x, y, z };
		}
	}
}
