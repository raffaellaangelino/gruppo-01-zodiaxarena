package com.l9_anagrams;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Motore di gioco di Zodiax Arena: valida i mazzi, calcola le statistiche delle carte e gioca le
 * partite. Ogni richiesta è indipendente dalle altre: lo chiama solo il backend, che conserva i
 * risultati.
 */
@SpringBootApplication
public class ZodiaxArenaEngineApplication {

	public static void main(String[] args) {
		SpringApplication.run(ZodiaxArenaEngineApplication.class, args);
	}

}
