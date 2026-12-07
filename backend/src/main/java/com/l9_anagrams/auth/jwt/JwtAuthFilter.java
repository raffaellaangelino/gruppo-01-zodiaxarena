package com.l9_anagrams.auth.jwt;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
	private static final String BEARER_PREFIX = "Bearer ";
	/** Attributo della richiesta con il sid dell'access token (lo usa lo stream SSE). */
	public static final String SESSION_ID_ATTRIBUTE = "zodiax.sessionId";

	private final JwtService jwtService;
	private final UserDetailsService userDetailsService;

	public JwtAuthFilter(JwtService jwtService, UserDetailsService uds) {
		this.jwtService = jwtService;
		this.userDetailsService = uds;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest req,
			HttpServletResponse res,
			FilterChain chain) throws ServletException, IOException {

		String token = resolveToken(req);
		if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
			authenticate(req, token);
		}
		chain.doFilter(req, res);
	}

	/** Autentica la richiesta se il token è valido; altrimenti la lascia anonima (Spring risponde 401). */
	private void authenticate(HttpServletRequest req, String token) {
		try {
			JwtService.AccessClaims claims = jwtService.parse(token);
			// Utente letto dal DB a ogni richiesta: serve per ruoli aggiornati e per chiudere i token
			// emessi prima di un cambio di credenziali (con i ruoli nel JWT questo controllo si perde)
			UserDetails user = userDetailsService.loadUserByUsername(claims.username());
			// Token emesso prima di un cambio di password o email: sessione chiusa
			if (user instanceof AppUserPrincipal principal
					&& principal.issuedBeforeCredentialsChange(claims.issuedAt())) {
				return;
			}
			var auth = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
			SecurityContextHolder.getContext().setAuthentication(auth);
			if (claims.sessionId() != null) {
				req.setAttribute(SESSION_ID_ATTRIBUTE, claims.sessionId());
			}
		} catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
			// invalid token: leave the request unauthenticated
		}
	}

	/**
	 * Header "Authorization: Bearer" se presente (compatibilità: frontend attuale, Swagger, test),
	 * altrimenti il cookie HttpOnly za_access.
	 */
	private static String resolveToken(HttpServletRequest req) {
		String header = req.getHeader("Authorization");
		if (header != null && header.startsWith(BEARER_PREFIX)) {
			return header.substring(BEARER_PREFIX.length());
		}
		Cookie cookie = WebUtils.getCookie(req, AuthCookies.ACCESS_COOKIE);
		return cookie != null && !cookie.getValue().isBlank() ? cookie.getValue() : null;
	}
}
