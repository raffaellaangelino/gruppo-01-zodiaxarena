package com.l9_anagrams.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.God;

/**
 * Il giocatore autenticato (§3.1).
 *
 * @param id                  uguale ad {@code appUserId} ({@code @MapsId})
 * @param god                 {@code null} finché non sceglie la Fazione
 * @param pityCounter         Stelle consecutive senza Leggendaria, per la garanzia del Sole
 * @param unreadNotifications 0 nelle risposte che non calcolano i contatori
 * @param pending             {@link Pending#NONE} nelle risposte che non calcolano i contatori
 */
public record PlayerResponseDto(
		Long id,
		Long appUserId,
		String nickName,
		long credits,
		God god,
		LocalDateTime lastGodChange,
		int pityCounter,
		SignResponseDto sunSign,
		int cardCount,
		List<Long> deckIds,
		PlayerOnboardingDto onboarding,
		long unreadNotifications,
		Pending pending) {

	/**
	 * Contatori sulle voci della barra (contratto §3.1), del solo giocatore autenticato.
	 *
	 * @param challenges sfide "Da giocare": ricevute in attesa e giocate ricevute non ancora viste
	 * @param trades     scambi ricevuti ancora PENDING (come la lista RECEIVED)
	 * @param replays    partite READY non ancora viste da questo giocatore, da sfidante o da sfidato
	 *                   (le sfide ricevute giocate e non viste contano anche in challenges)
	 */
	public record Pending(long challenges, long trades, long replays) {
		public static final Pending NONE = new Pending(0, 0, 0);
	}

	public static PlayerResponseDto from(Player player) {
		return from(player, Pending.NONE, 0);
	}

	/**
	 * @param pending             contatori sulle voci Sfide, Scambi e Rotoli
	 * @param unreadNotifications notifiche non lette, per la campanella
	 */
	public static PlayerResponseDto from(Player player, Pending pending, long unreadNotifications) {
		return new PlayerResponseDto(
				player.getId(),
				player.getAppUser() != null ? player.getAppUser().getId() : null,
				player.getNickName(),
				player.getCredits(),
				player.getGod(),
				player.getLastGodChange(),
				player.getPityCounter(),
				player.getSunSign() != null ? SignResponseDto.from(player.getSunSign()) : null,
				player.getPlayerCards().size(),
				player.getDecks().stream().map(d -> d.getId()).toList(),
				new PlayerOnboardingDto(player.getOnboardingStep() == null, player.getOnboardingStep()),
				unreadNotifications,
				pending);
	}
}