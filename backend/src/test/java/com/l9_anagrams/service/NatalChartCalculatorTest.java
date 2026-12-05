package com.l9_anagrams.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import org.junit.jupiter.api.Test;

class NatalChartCalculatorTest {
	private final NatalChartCalculator calculator = new NatalChartCalculator();

	/** J2000.0: longitudini geocentriche apparenti delle effemeridi (gradi). */
	@Test
	void longitudesMatchEphemerisAtJ2000() {
		Map<String, Double> lon = NatalChartCalculator.longitudes(Instant.parse("2000-01-01T12:00:00Z"));

		assertThat(lon.get("Sole")).isCloseTo(280.37, within(0.1));
		assertThat(lon.get("Luna")).isCloseTo(223.32, within(0.3));
		assertThat(lon.get("Mercurio")).isCloseTo(271.89, within(0.2));
		assertThat(lon.get("Venere")).isCloseTo(241.57, within(0.2));
		assertThat(lon.get("Marte")).isCloseTo(327.96, within(0.2));
		assertThat(lon.get("Giove")).isCloseTo(25.25, within(0.2));
		assertThat(lon.get("Saturno")).isCloseTo(40.40, within(0.2));
	}

	/** Esempio di Schlyter: 19 aprile 1990, 0:00 UT. */
	@Test
	void sunAndMoonMatchSchlyterExample() {
		Map<String, Double> lon = NatalChartCalculator.longitudes(Instant.parse("1990-04-19T00:00:00Z"));

		assertThat(lon.get("Sole")).isCloseTo(28.69, within(0.05));
		assertThat(lon.get("Luna")).isCloseTo(306.94, within(0.1));
	}

	/** Eclissi totale dell'8 aprile 2024 (~18:17 UT): Sole e Luna a ~19° dell'Ariete. */
	@Test
	void sunAndMoonAreTogetherDuringSolarEclipse() {
		Map<String, Double> lon = NatalChartCalculator.longitudes(Instant.parse("2024-04-08T18:17:00Z"));

		assertThat(lon.get("Luna")).isCloseTo(lon.get("Sole"), within(0.3));
		assertThat(NatalChartCalculator.signOf(lon.get("Luna"))).isEqualTo("Ariete");
	}

	@Test
	void signsOfJ2000Birth() {
		// 1 gennaio 2000, 13:00 a Roma = 12:00 UT
		Map<String, String> signs = calculator.planetSigns(LocalDate.of(2000, 1, 1), LocalTime.of(13, 0));

		assertThat(signs).containsExactly(
				Map.entry("Luna", "Scorpione"),
				Map.entry("Mercurio", "Capricorno"),
				Map.entry("Venere", "Sagittario"),
				Map.entry("Marte", "Acquario"),
				Map.entry("Giove", "Ariete"),
				Map.entry("Saturno", "Toro"));
	}

	/** L'ora si legge in Europe/Rome con l'ora legale: 14:30 del 15 luglio 1990 = 12:30 UT. */
	@Test
	void birthTimeUsesItalianSummerTime() {
		Map<String, String> signs = calculator.planetSigns(LocalDate.of(1990, 7, 15), LocalTime.of(14, 30));
		Map<String, Double> lon = NatalChartCalculator.longitudes(Instant.parse("1990-07-15T12:30:00Z"));

		NatalChartCalculator.PLANETS.forEach(planet ->
				assertThat(signs.get(planet)).isEqualTo(NatalChartCalculator.signOf(lon.get(planet))));
	}

	@Test
	void unknownTimeUsesNoon() {
		LocalDate date = LocalDate.of(1985, 11, 3);

		assertThat(calculator.planetSigns(date, null)).isEqualTo(calculator.planetSigns(date, LocalTime.NOON));
	}

	/** La Luna cambia segno in giornata: senza l'ora può risultare un segno diverso. */
	@Test
	void moonSignCanDependOnTheHour() {
		LocalDate date = findDayWhenMoonChangesSign();

		assertThat(calculator.planetSigns(date, LocalTime.of(0, 0)).get("Luna"))
				.isNotEqualTo(calculator.planetSigns(date, LocalTime.of(23, 59)).get("Luna"));
	}

	@Test
	void signBoundaries() {
		assertThat(NatalChartCalculator.signOf(0)).isEqualTo("Ariete");
		assertThat(NatalChartCalculator.signOf(29.999)).isEqualTo("Ariete");
		assertThat(NatalChartCalculator.signOf(30)).isEqualTo("Toro");
		assertThat(NatalChartCalculator.signOf(359.99)).isEqualTo("Pesci");
		assertThat(NatalChartCalculator.signOf(-0.01)).isEqualTo("Pesci");
		assertThat(NatalChartCalculator.signOf(360)).isEqualTo("Ariete");
	}

	private LocalDate findDayWhenMoonChangesSign() {
		LocalDate date = LocalDate.of(2001, 5, 1);
		for (int i = 0; i < 5; i++, date = date.plusDays(1)) {
			if (!calculator.planetSigns(date, LocalTime.of(0, 0)).get("Luna")
					.equals(calculator.planetSigns(date, LocalTime.of(23, 59)).get("Luna"))) {
				return date;
			}
		}
		throw new AssertionError("The Moon changes sign at least every ~2.5 days");
	}
}
