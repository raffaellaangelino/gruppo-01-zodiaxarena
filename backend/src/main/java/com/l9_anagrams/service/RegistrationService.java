package com.l9_anagrams.service;

import java.time.LocalDate;

import com.l9_anagrams.auth.dto.AdminUserCreateRequestDto;
import com.l9_anagrams.auth.dto.NicknameAvailabilityResponseDto;
import com.l9_anagrams.auth.dto.RegisterRequestDto;
import com.l9_anagrams.auth.dto.RegistrationPreviewResponseDto;
import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.exception.ConflictException;

/**
 * Registrazione di giocatori e admin, con il kit di benvenuto.
 *
 * <p>
 * Ogni account nuovo riceve 300 crediti, 7 creature (la carta del Sole nel suo segno e un pianeta
 * per ciascun altro, con ogni elemento presente al massimo 3 volte), un Ascendente a caso e un primo
 * mazzo con tutte queste carte. Resta da scegliere la Fazione (onboarding).
 */
public interface RegistrationService {

	/**
	 * Registra un giocatore.
	 *
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se mancano termini o conferma dell'età, la data
	 *                                  di nascita non è nel passato o il nickname non ha 3-16 lettere,
	 *                                  numeri o underscore
	 * @throws ConflictException        409 EMAIL_TAKEN se l'email è già registrata
	 * @throws ConflictException        409 NICKNAME_TAKEN se il nickname è già usato o riservato
	 */
	RegistrationResult register(RegisterRequestDto request);

	/**
	 * Registra un admin, con lo stesso kit di un giocatore: anche un admin può giocare.
	 *
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se la data di nascita o il nickname non sono validi
	 * @throws ConflictException        409 EMAIL_TAKEN se l'email è già registrata
	 * @throws ConflictException        409 NICKNAME_TAKEN se il nickname è già usato o riservato
	 */
	RegistrationResult registerAdmin(AdminUserCreateRequestDto request);

	/**
	 * Segno solare, elemento e Fazione proposta per una data di nascita, prima di registrarsi.
	 *
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se la data non è nel passato
	 */
	RegistrationPreviewResponseDto preview(LocalDate birthDate);

	/** @return non disponibile con motivo {@code INVALID_FORMAT} o {@code TAKEN} */
	NicknameAvailabilityResponseDto checkNicknameAvailability(String nickname);

	/**
	 * @param proposedFaction il Dio dell'elemento del segno solare, da proporre nell'onboarding
	 * @param email           già normalizzata, subject del token da emettere
	 */
	record RegistrationResult(PlayerResponseDto player, God proposedFaction, String email) {
	}
}