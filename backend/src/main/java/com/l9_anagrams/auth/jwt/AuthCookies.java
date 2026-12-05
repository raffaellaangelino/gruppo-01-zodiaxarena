package com.l9_anagrams.auth.jwt;

import java.time.Duration;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import com.l9_anagrams.auth.config.JwtProperties;

/**
 * Cookie HttpOnly di autenticazione. za_access viaggia su tutte le API,
 * za_refresh solo verso /api/auth (refresh e logout).
 * Protezione CSRF: SameSite=Strict e il controllo dell'origine di OriginCheckFilter.
 */
@Component
public class AuthCookies {
	public static final String ACCESS_COOKIE = "za_access";
	public static final String REFRESH_COOKIE = "za_refresh";
	private static final String ACCESS_PATH = "/api";
	private static final String REFRESH_PATH = "/api/auth";

	private final JwtProperties props;

	public AuthCookies(JwtProperties props) {
		this.props = props;
	}

	public ResponseCookie access(String jwt) {
		return build(ACCESS_COOKIE, jwt, ACCESS_PATH, props.accessTtl());
	}

	public ResponseCookie refresh(String refreshToken) {
		return build(REFRESH_COOKIE, refreshToken, REFRESH_PATH, props.refreshTtl());
	}

	public ResponseCookie clearAccess() {
		return build(ACCESS_COOKIE, "", ACCESS_PATH, Duration.ZERO);
	}

	public ResponseCookie clearRefresh() {
		return build(REFRESH_COOKIE, "", REFRESH_PATH, Duration.ZERO);
	}

	private ResponseCookie build(String name, String value, String path, Duration maxAge) {
		return ResponseCookie.from(name, value)
				.httpOnly(true)
				.secure(props.cookieSecure())
				.sameSite("Strict")
				.path(path)
				.maxAge(maxAge)
				.build();
	}
}
