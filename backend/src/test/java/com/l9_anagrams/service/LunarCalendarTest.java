package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LunarCalendarTest {

	private final LunarCalendar calendar = new LunarCalendar(Clock.systemUTC());

	/** Lune piene pubblicate (USNO, al minuto, UTC): l'algoritmo deve stare entro un minuto. */
	@ParameterizedTest
	@ValueSource(strings = {
			"2023-12-27T00:33:00Z",
			"2024-01-25T17:54:00Z",
			"2024-12-15T09:02:00Z",
			"2025-01-13T22:27:00Z",
			"2025-03-14T06:55:00Z",
			"2025-09-07T18:09:00Z",
			"2026-03-03T11:38:00Z",
			"2026-11-24T14:53:00Z",
			"2026-12-24T01:28:00Z" })
	void fullMoonsMatchPublishedTimes(String published) {
		Instant expected = Instant.parse(published);
		Instant computed = calendar.cycleAt(expected.plus(Duration.ofHours(1))).start();
		long diff = Math.abs(Duration.between(expected, computed).getSeconds());
		assertTrue(diff <= 60, () -> "luna piena " + published + ": calcolata " + computed);
	}

	@Test
	void cycleGoesFromFullMoonToTheNextOne() {
		LunarCycle cycle = calendar.cycleAt(Instant.parse("2026-12-03T10:00:00Z"));

		assertEquals(Instant.parse("2026-11-24T14:53:33Z"), cycle.start());
		assertEquals(Instant.parse("2026-12-24T01:28:15Z"), cycle.end());
	}

	@Test
	void fullMoonInstantStartsTheNewCycle() {
		Instant fullMoon = Instant.parse("2026-12-24T01:28:15Z");

		assertEquals(fullMoon, calendar.cycleAt(fullMoon).start());
		assertEquals(Instant.parse("2027-01-22T12:17:22Z"), calendar.cycleAt(fullMoon).end());
		// un secondo prima si è ancora nel ciclo precedente
		assertEquals(fullMoon, calendar.cycleAt(fullMoon.minusSeconds(1)).end());
	}

	@Test
	void factionWindowLasts72HoursFromTheFullMoon() {
		LunarCycle cycle = calendar.cycleAt(Instant.parse("2026-12-25T00:00:00Z"));
		Instant opensAt = cycle.start();
		Instant closesAt = cycle.factionWindowEnd();

		assertEquals(Duration.ofHours(72), Duration.between(opensAt, closesAt));
		assertFalse(calendar.cycleAt(opensAt.minusNanos(1)).isFactionWindowOpen(opensAt.minusNanos(1)));
		assertTrue(cycle.isFactionWindowOpen(opensAt));
		assertTrue(cycle.isFactionWindowOpen(closesAt.minusNanos(1)));
		assertFalse(cycle.isFactionWindowOpen(closesAt));
	}

	@Test
	void sameInstantInAnotherTimezoneGivesTheSameCycle() {
		Instant utc = Instant.parse("2026-12-24T01:30:00Z");
		Instant rome = ZonedDateTime.parse("2026-12-24T02:30:00+01:00[Europe/Rome]").toInstant();

		assertEquals(calendar.cycleAt(utc), calendar.cycleAt(rome));
	}

	@Test
	void cyclesAreContiguousOverManyYears() {
		Instant t = Instant.parse("2020-01-01T00:00:00Z");
		LunarCycle cycle = calendar.cycleAt(t);
		for (int i = 0; i < 150; i++) {
			LunarCycle next = calendar.cycleAt(cycle.end());
			assertEquals(cycle.end(), next.start());
			long days = Duration.between(next.start(), next.end()).toHours();
			// mese sinodico: tra 29,2 e 29,9 giorni
			assertTrue(days > 29 * 24 && days < 30 * 24, () -> "ciclo anomalo " + next);
			cycle = next;
		}
	}

	@Test
	void nowComesFromTheInjectedClock() {
		Instant fixed = Instant.parse("2026-12-25T00:00:00Z");
		LunarCalendar fixedCalendar = new LunarCalendar(Clock.fixed(fixed, ZoneOffset.UTC));

		assertEquals(fixed, fixedCalendar.now());
		assertEquals(Instant.parse("2026-12-24T01:28:15Z"), fixedCalendar.currentCycle().start());
	}
}
