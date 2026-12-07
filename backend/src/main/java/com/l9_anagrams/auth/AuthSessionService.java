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
import com.l9_anagrams.service.NotificationSseRegistry;

/** Apertura, rinnovo e chiusura della sessione: access token JWT e refresh token, entrambi in cookie HttpOnly. */
@Service
public class AuthSessionService {
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final UserDetailsService userDetailsService;
	private final AuthCookies cookies;
	private final NotificationSseRegistry sseRegistry;

	public AuthSessionService(
			JwtService jwtService,
			RefreshTokenService refreshTokenService,
			UserDetailsService userDetailsService,
			AuthCookies cookies,
			NotificationSseRegistry sseRegistry) {
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
		this.userDetailsService = userDetailsService;
		this.cookies = cookies;
		this.sseRegistry = sseRegistry;
	}

	/**
	 * Sessione emessa al login o dopo un cambio di credenziali.
	 *
	 * @param accessToken   JWT, va anche nel body per i client che non usano i cookie
	 * @param expiresIn     durata dell'access token in secondi
	 * @param cookieHeaders {@code Set-Cookie} per {@code za_access} e {@code za_refresh}
	 */
	public record AuthSession(String accessToken, long expiresIn, boolean admin, HttpHeaders cookieHeaders) {
	}

	/** Login: pulisce i refresh token scaduti o revocati dell'utente e apre una nuova sessione. */
	public AuthSession login(AppUserPrincipal user) {
		refreshTokenService.purge(user.userId());
		return start(user);
	}

	/** Apre una sessione per un utente appena autenticato o registrato. */
	public AuthSession start(AppUserPrincipal user) {
		String sessionId = RefreshTokenService.newSessionId();
		return session(user, refreshTokenService.issue(user.userId(), sessionId), sessionId);
	}

	/**
	 * Rotazione del refresh token: il vecchio non vale più, la sessione ({@code sid}) resta la stessa.
	 *
	 * @param refreshToken dal cookie {@code za_refresh}, {@code null} ammesso
	 * @return vuoto se il token è assente, sconosciuto, scaduto o revocato
	 */
	public Optional<AuthSession> refresh(String refreshToken) {
		if (!(refreshTokenService.rotate(refreshToken) instanceof Rotated rotated)) {
			return Optional.empty();
		}
		UserDetails user = userDetailsService.loadUserByUsername(rotated.email());
		return Optional.of(session(user, rotated.refreshToken(), rotated.sessionId()));
	}

	/**
	 * Revoca il refresh token (se c'è) e chiude gli stream SSE della sua sessione, solo quelli:
	 * gli altri dispositivi dello stesso giocatore restano collegati. Idempotente.
	 */
	public void logout(String refreshToken) {
		refreshTokenService.revoke(refreshToken).ifPresent(session -> sseRegistry.closeSession(
				session.userId(), session.sessionId(), NotificationSseRegistry.REASON_LOGOUT));
	}

	/** Header {@code Set-Cookie} che cancellano {@code za_access} e {@code za_refresh} ({@code Max-Age=0}). */
	public HttpHeaders clearedCookieHeaders() {
		return headers(cookies.clearAccess(), cookies.clearRefresh());
	}

	private AuthSession session(UserDetails user, String refreshToken, String sessionId) {
		String accessToken = jwtService.generateToken(user, sessionId);
		return new AuthSession(accessToken, jwtService.accessTtlSeconds(), JwtService.isAdmin(user),
				headers(cookies.access(accessToken), cookies.refresh(refreshToken)));
	}

	private static HttpHeaders headers(ResponseCookie access, ResponseCookie refresh) {
		HttpHeaders headers = new HttpHeaders();
		headers.add(HttpHeaders.SET_COOKIE, access.toString());
		headers.add(HttpHeaders.SET_COOKIE, refresh.toString());
		return headers;
	}
}
