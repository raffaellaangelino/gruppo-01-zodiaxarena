package com.l9_anagrams.dto.notification;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Notifiche da segnare come lette (contratto §13.2): {@code { "ids": [301] }} oppure {@code { "all": true }}, non entrambi. */
public record NotificationReadRequestDto(
		@Schema(description = "Notifications to mark as read", example = "[301]") List<Long> ids,
		@Schema(description = "true marks every notification as read", example = "false") Boolean all) {

	public boolean markAll() {
		return Boolean.TRUE.equals(all);
	}

	public boolean markIds() {
		return ids != null && !ids.isEmpty();
	}
}
