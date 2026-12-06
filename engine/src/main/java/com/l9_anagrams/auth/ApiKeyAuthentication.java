package com.l9_anagrams.auth;

import java.util.Collection;

import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

/**
 * Autenticazione di una richiesta con l'header X-API-KEY corretto. L'unico chiamante è il
 * backend, quindi non c'è un utente: il principal è la chiave stessa e non ci sono credenziali.
 */
public class ApiKeyAuthentication extends AbstractAuthenticationToken {

	private final String apiKey;

	/** Nasce già autenticata: la chiave è stata confrontata da {@link AuthFilter}. */
	public ApiKeyAuthentication(String apiKey, Collection<? extends GrantedAuthority> authorities) {
		super(authorities);
		this.apiKey = apiKey;
		setAuthenticated(true);
	}

	@Override
	public @Nullable Object getCredentials() {
		return null;
	}

	@Override
	public @Nullable Object getPrincipal() {
		return apiKey;
	}

}