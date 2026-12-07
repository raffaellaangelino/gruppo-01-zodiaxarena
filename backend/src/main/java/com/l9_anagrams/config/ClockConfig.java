package com.l9_anagrams.config;

import java.time.Clock;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Orologio del calendario lunare ({@code LunarCalendar}: Fazione, limite Luna Piena, Home), in UTC.
 *
 * <p>
 * {@code zodiax.clock.offset} ({@code ZODIAX_CLOCK_OFFSET}, durata ISO-8601, default {@code PT0S}) lo sposta
 * in avanti o indietro: serve solo a provare a mano la finestra della Fazione e il limite della Luna Piena
 * senza aspettare la luna piena. Token, crediti e missioni usano sempre l'ora vera.
 */
@Configuration
public class ClockConfig {

	private static final Logger log = LoggerFactory.getLogger(ClockConfig.class);

	@Bean
	public Clock gameClock(@Value("${zodiax.clock.offset:PT0S}") Duration offset) {
		if (offset.isZero()) {
			return Clock.systemUTC();
		}
		log.warn("Orologio del calendario lunare spostato di {} (zodiax.clock.offset): solo per i test", offset);
		return Clock.offset(Clock.systemUTC(), offset);
	}
}
