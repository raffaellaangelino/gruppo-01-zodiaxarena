package com.l9_anagrams.auth;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.PasswordResetToken;

public interface PasswordResetTokenRepo extends JpaRepository<PasswordResetToken, Long> {

	@EntityGraph(attributePaths = "appUser")
	Optional<PasswordResetToken> findByTokenHash(String tokenHash);

	boolean existsByAppUserIdAndCreatedAtAfter(Long appUserId, Instant since);

	/** Cancella tutti i token di recupero dell'utente, usati o no. */
	@Modifying
	@Query("delete from PasswordResetToken t where t.appUser.id = :userId")
	int deleteAllByUser(@Param("userId") Long userId);
}
