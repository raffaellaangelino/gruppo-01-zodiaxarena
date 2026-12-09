package com.l9_anagrams.dto.notification;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.entity.Notification;

import io.swagger.v3.oas.annotations.media.Schema;

/** A cosa si riferisce la notifica: solo i campi valorizzati (es. {@code { "challengeId": 31 }}). */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Ids the notification points to; only the ones that apply are present")
public record NotificationRefDto(
		@Schema(example = "31") Long challengeId,
		@Schema(example = "12") Long matchId,
		@Schema(example = "8") Long tradeId,
		@Schema(example = "6") Long friendshipId) {

	public static NotificationRefDto challenge(Long challengeId) {
		return new NotificationRefDto(challengeId, null, null, null);
	}

	public static NotificationRefDto match(Long challengeId, Long matchId) {
		return new NotificationRefDto(challengeId, matchId, null, null);
	}

	public static NotificationRefDto trade(Long tradeId) {
		return new NotificationRefDto(null, null, tradeId, null);
	}

	public static NotificationRefDto friendship(Long friendshipId) {
		return new NotificationRefDto(null, null, null, friendshipId);
	}

	public static NotificationRefDto from(Notification notification) {
		return new NotificationRefDto(
				notification.getChallengeId(),
				notification.getMatchId(),
				notification.getTradeId(),
				notification.getFriendshipId());
	}
}
