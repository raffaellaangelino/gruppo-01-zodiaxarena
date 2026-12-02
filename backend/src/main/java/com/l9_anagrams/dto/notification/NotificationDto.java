package com.l9_anagrams.dto.notification;

import java.time.Instant;
import java.time.ZoneId;

import com.l9_anagrams.dto.PlayerReferenceDto;
import com.l9_anagrams.entity.Notification;
import com.l9_anagrams.enums.NotificationType;

import io.swagger.v3.oas.annotations.media.Schema;

/** Una notifica di GET /api/notifications (contratto §13.1). createdAt è in UTC con la Z (§1.1). */
public record NotificationDto(
		@Schema(example = "301") Long id,
		NotificationType type,
		@Schema(example = "2026-11-11T08:00:00Z") Instant createdAt,
		boolean read,
		@Schema(description = "Player who caused the event; null for system notifications") PlayerReferenceDto actor,
		NotificationRefDto ref) {

	public static NotificationDto from(Notification notification) {
		return new NotificationDto(
				notification.getId(),
				notification.getType(),
				// Le date si salvano nell'ora del server (come nelle altre entità): qui diventano UTC
				notification.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant(),
				notification.getReadAt() != null,
				notification.getActor() == null ? null : PlayerReferenceDto.from(notification.getActor()),
				NotificationRefDto.from(notification));
	}
}
