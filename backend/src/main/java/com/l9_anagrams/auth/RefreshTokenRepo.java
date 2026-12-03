package com.l9_anagrams.auth;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.RefreshToken;

public interface RefreshTokenRepo extends JpaRepository<RefreshToken, Long> {

	@EntityGraph(attributePaths = "appUser")
	Optional<RefreshToken> findByTokenHash(String tokenHash);

	@Modifying
	@Query("update RefreshToken t set t.revokedAt = :now "
			+ "where t.appUser.id = :userId and t.revokedAt is null")
	int revokeAllActive(@Param("userId") Long userId, @Param("now") Instant now);

	@Modifying
	@Query("delete from RefreshToken t "
			+ "where t.appUser.id = :userId and (t.revokedAt is not null or t.expiresAt <= :now)")
	int deleteExpiredOrRevoked(@Param("userId") Long userId, @Param("now") Instant now);

	@Modifying
	@Query("delete from RefreshToken t where t.appUser.id = :userId")
	int deleteAllByUser(@Param("userId") Long userId);
}
