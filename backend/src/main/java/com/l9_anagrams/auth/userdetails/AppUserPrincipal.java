package com.l9_anagrams.auth.userdetails;

import java.time.Instant;
import java.util.Collection;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Utente autenticato. {@link #userId()} è anche l'id del giocatore ({@code @MapsId}).
 *
 * @param credentialsChangedAt ultimo cambio di password o email: gli access token emessi prima
 *                             sono rifiutati; {@code null} se non sono mai cambiate
 */
public record AppUserPrincipal(
		Long userId,
		String email,
		String passwordHash,
		Collection<? extends GrantedAuthority> authorities,
		Instant credentialsChangedAt) implements UserDetails {

	public AppUserPrincipal(
			Long userId,
			String email,
			String passwordHash,
			Collection<? extends GrantedAuthority> authorities) {
		this(userId, email, passwordHash, authorities, null);
	}

	/**
	 * Vero se un access token emesso in {@code issuedAt} è precedente all'ultimo cambio delle credenziali.
	 *
	 * @param issuedAt {@code null} ammesso: un token senza {@code iat} vale come emesso prima
	 */
	public boolean issuedBeforeCredentialsChange(Instant issuedAt) {
		return credentialsChangedAt != null && (issuedAt == null || issuedAt.isBefore(credentialsChangedAt));
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return authorities;
	}

	@Override
	public String toString() { // records print every field by default
		return "AppUserPrincipal[id=" + userId + ", email=" + email + "]";
	}
}
