package com.l9_anagrams.repo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Notification;

public interface NotificationRepo extends JpaRepository<Notification, Long> {

	/**
	 * Prima pagina delle notifiche, dalla più recente.
	 *
	 * <p>
	 * L'attore si carica nella stessa query, per non farne una per riga.
	 */
	@Query("""
			select n from Notification n left join fetch n.actor
			where n.recipient.id = :recipientId
			order by n.id desc
			""")
	List<Notification> findPage(@Param("recipientId") Long recipientId, Pageable pageable);

	/** Pagine successive: notifiche con id minore del cursore. */
	@Query("""
			select n from Notification n left join fetch n.actor
			where n.recipient.id = :recipientId and n.id < :cursor
			order by n.id desc
			""")
	List<Notification> findPageBefore(@Param("recipientId") Long recipientId, @Param("cursor") Long cursor,
			Pageable pageable);

	long countByRecipientIdAndReadAtIsNull(Long recipientId);

	/**
	 * Segna come lette le notifiche indicate, solo se sono del destinatario e non ancora lette.
	 *
	 * @return quante notifiche sono cambiate
	 */
	@Modifying
	@Query("""
			update Notification n set n.readAt = :now
			where n.recipient.id = :recipientId and n.readAt is null and n.id in :ids
			""")
	int markRead(@Param("recipientId") Long recipientId, @Param("ids") Collection<Long> ids,
			@Param("now") LocalDateTime now);

	/**
	 * Segna come lette tutte le notifiche non lette del destinatario.
	 *
	 * @return quante notifiche sono cambiate
	 */
	@Modifying
	@Query("update Notification n set n.readAt = :now where n.recipient.id = :recipientId and n.readAt is null")
	int markAllRead(@Param("recipientId") Long recipientId, @Param("now") LocalDateTime now);

	/**
	 * Cancella le notifiche create prima di {@code before}, per il job di pulizia.
	 *
	 * @return quante notifiche sono state cancellate
	 */
	@Modifying
	@Query("delete from Notification n where n.createdAt < :before")
	int deleteCreatedBefore(@Param("before") LocalDateTime before);
}
