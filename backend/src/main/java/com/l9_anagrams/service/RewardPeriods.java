package com.l9_anagrams.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.l9_anagrams.config.RewardsProperties;
import com.l9_anagrams.enums.MissionPeriod;

/**
 * Orologio e periodi di crediti e missioni, nella zona di {@code zodiax.rewards.zone}.
 *
 * <p>
 * Il giorno parte da mezzanotte, la settimana da lunedì, il mese dal giorno 1. Il cambio di periodo
 * non richiede scheduler: un nuovo inizio periodo vuol dire nuove righe.
 */
@Component
public class RewardPeriods {
	private final Clock clock;

	@Autowired
	public RewardPeriods(RewardsProperties properties) {
		this(Clock.system(properties.zoneId()));
	}

	/** Per i test: un orologio fisso, con la sua zona. */
	public RewardPeriods(Clock clock) {
		this.clock = clock;
	}

	public Instant now() {
		return clock.instant();
	}

	public LocalDate today() {
		return LocalDate.now(clock);
	}

	public ZoneId zone() {
		return clock.getZone();
	}

	/** Primo giorno del periodo che contiene il giorno indicato; la missione speciale è settimanale. */
	public LocalDate periodStart(MissionPeriod period, LocalDate day) {
		return switch (period) {
			case DAILY -> day;
			case WEEKLY, SPECIAL_WEEKLY -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
			case MONTHLY -> day.withDayOfMonth(1);
		};
	}

	/** Primo giorno del periodo successivo (escluso dal periodo). */
	public LocalDate periodEnd(MissionPeriod period, LocalDate day) {
		LocalDate start = periodStart(period, day);
		return switch (period) {
			case DAILY -> start.plusDays(1);
			case WEEKLY, SPECIAL_WEEKLY -> start.plusWeeks(1);
			case MONTHLY -> start.plusMonths(1);
		};
	}

	/** Istante in cui il periodo in corso si rinnova ({@code renewsAt}). */
	public Instant renewsAt(MissionPeriod period) {
		return startOf(periodEnd(period, today()));
	}

	/** Mezzanotte del giorno nella zona configurata. */
	public Instant startOf(LocalDate day) {
		return day.atStartOfDay(zone()).toInstant();
	}
}
