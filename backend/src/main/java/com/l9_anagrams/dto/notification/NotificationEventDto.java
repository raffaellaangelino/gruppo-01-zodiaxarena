package com.l9_anagrams.dto.notification;

import com.l9_anagrams.enums.NotificationType;

/** Dati dell'evento SSE NOTIFICATION_CREATED: avvisa e basta, la notifica si legge da GET /api/notifications. */
public record NotificationEventDto(Long notificationId, NotificationType type) {
}
