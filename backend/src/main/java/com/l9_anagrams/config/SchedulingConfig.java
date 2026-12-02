package com.l9_anagrams.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Attiva i metodi @Scheduled (es. la pulizia delle notifiche vecchie). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
