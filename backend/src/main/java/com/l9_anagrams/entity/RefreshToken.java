package com.l9_anagrams.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Refresh token opaco.
 *
 * <p>
 * Nel DB c'è solo l'hash SHA-256 (hex), mai il token in chiaro. Con {@code revokedAt} a {@code null}
 * il token è attivo.
 */
@Entity
@Table(name = "refresh_token")
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "app_user_id", nullable = false)
	private AppUser appUser;

	@Column(nullable = false, unique = true, length = 64)
	private String tokenHash;

	@Column(nullable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant expiresAt;

	private Instant revokedAt;

	/**
	 * Sessione, cioè un login su un dispositivo: resta uguale a ogni rotazione del token.
	 *
	 * <p>
	 * È il claim {@code sid} dell'access token. Serve a chiudere al logout solo gli stream SSE di quella
	 * sessione. {@code null} per i token emessi prima che esistesse.
	 */
	@Column(length = 36)
	private String sessionId;

	public RefreshToken(AppUser appUser, String tokenHash, Instant createdAt, Instant expiresAt, String sessionId) {
		this.appUser = appUser;
		this.tokenHash = tokenHash;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
		this.sessionId = sessionId;
	}

	public boolean isRevoked() {
		return revokedAt != null;
	}

	public boolean isExpired(Instant now) {
		return !expiresAt.isAfter(now);
	}
}
