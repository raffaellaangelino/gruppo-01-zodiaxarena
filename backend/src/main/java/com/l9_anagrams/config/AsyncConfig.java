package com.l9_anagrams.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Attiva i metodi {@code @Async} (es. l'invio dell'email di recupero password). */
@Configuration
@EnableAsync
public class AsyncConfig {
}
