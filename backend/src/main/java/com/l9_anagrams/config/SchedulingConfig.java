package com.l9_anagrams.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Attiva i metodi {@code @Scheduled}: scadenze, pulizia delle notifiche, ping SSE. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
