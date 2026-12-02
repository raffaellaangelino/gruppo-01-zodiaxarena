package com.l9_anagrams.dto.notification;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Pagina a cursore (contratto §1.1): nextCursor null = non ce ne sono altre. */
public record NotificationListDto(
		List<NotificationDto> items,
		@Schema(description = "Pass it as cursor to get the next page; null when there are no more", example = "281") String nextCursor) {
}
