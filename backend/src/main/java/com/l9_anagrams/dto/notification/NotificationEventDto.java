package com.l9_anagrams.dto.notification;

import com.l9_anagrams.enums.NotificationType;

/** Evento SSE {@code NOTIFICATION_CREATED}: avvisa e basta, la notifica si legge da {@code GET /api/notifications}. */
public record NotificationEventDto(Long notificationId, NotificationType type) {
}
