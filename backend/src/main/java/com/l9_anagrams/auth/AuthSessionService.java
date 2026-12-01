package com.l9_anagrams.auth;

import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

import com.l9_anagrams.auth.RefreshTokenService.Rotated;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.auth.jwt.JwtService;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;

/**
 * Apertura, rinnovo e chiusura della sessione: access token JWT + refresh token, entrambi in cookie HttpOnly.
 */
@Service
public class AuthSessionService {
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final UserDetailsService userDetailsService;
	private final AuthCookies cookies;

	public AuthSessionService(
			JwtService jwtService,
			RefreshTokenService refreshTokenService,
			UserDetailsService userDetailsService,
			AuthCookies cookies) {
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
		this.userDetailsService = userDetailsService;
		this.cookies = cookies;
	}

	/** Sessione emessa: token e expiresIn per il body, cookie da mettere nell'header Set-Cookie. */
	public record AuthSession(String accessToken, long expiresIn, HttpHeaders cookieHeaders) {
	}

	/** Login: pulisce i refresh token scaduti o revocati dell'utente e apre una nuova sessione. */
	public AuthSession login(AppUserPrincipal user) {
		refreshTokenService.purge(user.userId());
		return start(user);
	}

	/** Apre una sessione per un utente appena autenticato o registrato. */
	public AuthSession start(AppUserPrincipal user) {
		return session(user, refreshTokenService.issue(user.userId()));
	}

	/** Rotazione del refresh token. Vuoto se il token è assente, sconosciuto, scaduto o revocato. */
	public Optional<AuthSession> refresh(String refreshToken) {
		if (!(refreshTokenService.rotate(refreshToken) instanceof Rotated rotated)) {
			return Optional.empty();
		}
		UserDetails user = userDetailsService.loadUserByUsername(rotated.email());
		return Optional.of(session(user, rotated.refreshToken()));
	}

	/** Revoca il refresh token (se c'è). Idempotente. */
	public void logout(String refreshToken) {
		refreshTokenService.revoke(refreshToken);
	}

	/** Header Set-Cookie che cancellano za_access e za_refresh (Max-Age=0). */
	public HttpHeaders clearedCookieHeaders() {
		return headers(cookies.clearAccess(), cookies.clearRefresh());
	}

	private AuthSession session(UserDetails user, String refreshToken) {
		String accessToken = jwtService.generateToken(user);
		return new AuthSession(accessToken, jwtService.accessTtlSeconds(),
				headers(cookies.access(accessToken), cookies.refresh(refreshToken)));
	}

	private static HttpHeaders headers(ResponseCookie access, ResponseCookie refresh) {
		HttpHeaders headers = new HttpHeaders();
		headers.add(HttpHeaders.SET_COOKIE, access.toString());
		headers.add(HttpHeaders.SET_COOKIE, refresh.toString());
		return headers;
	}
}
