package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.periodsAt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.enums.MissionPeriod;

/** Cambio di giorno, settimana e mese nella zona configurata; inizio della stagione zodiacale. */
class RewardPeriodsTest {

	@Test
	void dayStartsAtMidnightOfTheConfiguredZone() {
		// 23:30 UTC del 30 novembre = 00:30 del 1° dicembre a Roma
		Instant instant = Instant.parse("2026-11-30T23:30:00Z");

		assertEquals(LocalDate.of(2026, 11, 30), periodsAt(instant, "UTC").today());
		RewardPeriods rome = periodsAt(instant, "Europe/Rome");
		assertEquals(LocalDate.of(2026, 12, 1), rome.today());
		assertEquals(Instant.parse("2026-11-30T23:00:00Z"), rome.startOf(rome.today()));
		assertEquals(Instant.parse("2026-12-01T23:00:00Z"), rome.renewsAt(MissionPeriod.DAILY));
	}

	@Test
	void weekStartsOnMonday() {
		RewardPeriods periods = periodsAt(Instant.parse("2026-12-02T10:00:00Z")); // mercoledì
		assertEquals(LocalDate.of(2026, 11, 30), periods.periodStart(MissionPeriod.WEEKLY, periods.today()));
		assertEquals(LocalDate.of(2026, 11, 30), periods.periodStart(MissionPeriod.SPECIAL_WEEKLY, periods.today()));
		assertEquals(Instant.parse("2026-12-07T00:00:00Z"), periods.renewsAt(MissionPeriod.WEEKLY));

		// Domenica sera e lunedì mattina sono in settimane diverse
		LocalDate sunday = LocalDate.of(2026, 12, 6);
		assertEquals(LocalDate.of(2026, 11, 30), periods.periodStart(MissionPeriod.WEEKLY, sunday));
		assertEquals(LocalDate.of(2026, 12, 7), periods.periodStart(MissionPeriod.WEEKLY, sunday.plusDays(1)));
	}

	@Test
	void weekChangesAtMidnightOfTheConfiguredZone() {
		// Domenica 23:30 UTC = lunedì 00:30 a Roma: settimana nuova solo a Roma
		Instant instant = Instant.parse("2026-12-06T23:30:00Z");
		RewardPeriods utc = periodsAt(instant, "UTC");
		RewardPeriods rome = periodsAt(instant, "Europe/Rome");
		assertEquals(LocalDate.of(2026, 11, 30), utc.periodStart(MissionPeriod.WEEKLY, utc.today()));
		assertEquals(LocalDate.of(2026, 12, 7), rome.periodStart(MissionPeriod.WEEKLY, rome.today()));
	}

	@Test
	void monthStartsOnDayOne() {
		Instant instant = Instant.parse("2026-11-30T23:30:00Z");
		RewardPeriods utc = periodsAt(instant, "UTC");
		RewardPeriods rome = periodsAt(instant, "Europe/Rome");
		assertEquals(LocalDate.of(2026, 11, 1), utc.periodStart(MissionPeriod.MONTHLY, utc.today()));
		assertEquals(Instant.parse("2026-12-01T00:00:00Z"), utc.renewsAt(MissionPeriod.MONTHLY));
		assertEquals(LocalDate.of(2026, 12, 1), rome.periodStart(MissionPeriod.MONTHLY, rome.today()));
		assertEquals(Instant.parse("2026-12-31T23:00:00Z"), rome.renewsAt(MissionPeriod.MONTHLY));
	}

	@Test
	void seasonStartIsTheFirstDayOfTheZodiacSign() {
		SunSignCalculator calculator = new SunSignCalculator();
		assertEquals(LocalDate.of(2026, 11, 22), calculator.seasonStart(LocalDate.of(2026, 12, 2)));
		assertEquals(LocalDate.of(2026, 11, 22), calculator.seasonStart(LocalDate.of(2026, 11, 22)));
		assertEquals(LocalDate.of(2026, 10, 23), calculator.seasonStart(LocalDate.of(2026, 11, 21)));
		// Capricorno a cavallo d'anno
		assertEquals(LocalDate.of(2026, 12, 22), calculator.seasonStart(LocalDate.of(2026, 12, 31)));
		assertEquals(LocalDate.of(2026, 12, 22), calculator.seasonStart(LocalDate.of(2027, 1, 19)));
		assertEquals(LocalDate.of(2027, 1, 20), calculator.seasonStart(LocalDate.of(2027, 1, 20)));
	}
}
