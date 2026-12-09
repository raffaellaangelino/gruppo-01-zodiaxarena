package com.l9_anagrams.auth;

import java.io.IOException;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Autentica le richieste che hanno l'header X-API-KEY uguale alla chiave configurata.
 *
 * <p>
 * Non rifiuta niente: se la chiave manca o è sbagliata la richiesta prosegue senza autenticazione
 * e la respinge {@link SecurityConfig} con 401 (tranne gli endpoint pubblici).
 * </p>
 */
public class AuthFilter extends OncePerRequestFilter {

	private final String expectedApiKey;

	/** @param expectedApiKey la chiave condivisa con il backend; se è null nessuna richiesta passa */
	public AuthFilter(String expectedApiKey) {
		this.expectedApiKey = expectedApiKey;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String requestApiKey = request.getHeader("X-API-KEY");

		if (expectedApiKey != null && !expectedApiKey.isBlank() && expectedApiKey.equals(requestApiKey)) {
			ApiKeyAuthentication authentication = new ApiKeyAuthentication(requestApiKey,
					AuthorityUtils.NO_AUTHORITIES);
			SecurityContextHolder.getContext().setAuthentication(authentication);
		}
		filterChain.doFilter(request, response);
	}

}