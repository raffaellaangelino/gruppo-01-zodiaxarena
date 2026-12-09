package com.l9_anagrams.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.repo.NotificationRepo;

/** Cancella ogni notte le notifiche più vecchie di {@code zodiax.notifications.retention-days} (default 30). */
@Component
public class NotificationCleanupJob {
	private static final Logger log = LoggerFactory.getLogger(NotificationCleanupJob.class);

	private final NotificationRepo notificationRepo;
	private final int retentionDays;

	public NotificationCleanupJob(NotificationRepo notificationRepo,
			@Value("${zodiax.notifications.retention-days:30}") int retentionDays) {
		this.notificationRepo = notificationRepo;
		this.retentionDays = retentionDays;
	}

	@Scheduled(cron = "${zodiax.notifications.cleanup-cron:0 30 3 * * *}")
	@Transactional
	public void deleteOld() {
		int deleted = notificationRepo.deleteCreatedBefore(LocalDateTime.now().minusDays(retentionDays));
		if (deleted > 0) {
			log.info("Deleted {} notifications older than {} days", deleted, retentionDays);
		}
	}
}
