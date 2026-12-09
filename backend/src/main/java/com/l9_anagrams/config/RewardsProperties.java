package com.l9_anagrams.config;

import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Crediti di fine sfida e periodi delle missioni ({@code zodiax.rewards.*}).
 *
 * @param zone      fuso orario per giorno, settimana e mese (giorno da mezzanotte,
 *                  settimana da lunedì, mese dal giorno 1)
 * @param challenge crediti di fine sfida e limiti anti-farming
 * @param natalDeck crediti per il mazzo natale completato (una sola volta)
 */
@ConfigurationProperties(prefix = "zodiax.rewards")
@Validated
public record RewardsProperties(
		@DefaultValue("UTC") @NotBlank String zone,
		@DefaultValue @Valid Challenge challenge,
		@DefaultValue("200") @Min(0) int natalDeck) {

	public ZoneId zoneId() {
		return ZoneId.of(zone);
	}

	/**
	 * @param win                   crediti per una vittoria
	 * @param played                crediti per una sconfitta o un pareggio
	 * @param dailyLimit            sfide premiate al giorno per giocatore
	 * @param perOpponentDailyLimit sfide premiate al giorno contro lo stesso avversario
	 */
	public record Challenge(
			@DefaultValue("5") @Min(0) int win,
			@DefaultValue("2") @Min(0) int played,
			@DefaultValue("5") @Min(0) int dailyLimit,
			@DefaultValue("1") @Min(0) int perOpponentDailyLimit) {
	}
}
