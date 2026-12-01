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

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
	private static final String BEARER_PREFIX = "Bearer ";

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
		if (token != null) {
			try {
				String username = jwtService.extractUsername(token);
				if (SecurityContextHolder.getContext().getAuthentication() == null) {
					// TODO legge l'utente da db ad ogni richiesta, possibile utilizzare cache o
					// aggiungere i ruoli nel JWT
					UserDetails user = userDetailsService.loadUserByUsername(username);
					var auth = new UsernamePasswordAuthenticationToken(
							user, null, user.getAuthorities());
					SecurityContextHolder.getContext().setAuthentication(auth);
				}
			} catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
				// invalid token: leave the request unauthenticated; Spring will return 401
			}
		}
		chain.doFilter(req, res);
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
