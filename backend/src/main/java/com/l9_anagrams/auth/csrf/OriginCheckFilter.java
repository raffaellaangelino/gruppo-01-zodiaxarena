package com.l9_anagrams.auth.csrf;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import com.l9_anagrams.auth.config.SecurityConfig;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.exception.ApiErrorCode;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Protezione CSRF delle richieste che modificano dati (POST, PUT, PATCH, DELETE sotto {@code /api}) (B19).
 *
 * <p>
 * I cookie di sessione ({@code za_access}, {@code za_refresh}) partono da soli anche da un'altra pagina:
 * per questo, oltre a {@code SameSite=Strict} (che non distingue porte diverse dello stesso host), il browser
 * deve dichiarare un'origine ammessa.
 * <ul>
 * <li>Header {@code Authorization: Bearer}: nessun controllo. Un'altra origine non può aggiungerlo
 * senza CORS, che il backend non abilita; e con l'header il cookie non viene usato.</li>
 * <li>{@code Origin} presente: deve essere tra le origini ammesse (anche senza cookie: evita il login
 * forzato da un'altra pagina).</li>
 * <li>{@code Origin} assente e cookie di sessione presenti: serve un {@code Referer} di un'origine
 * ammessa.</li>
 * <li>{@code Origin} assente e nessun cookie (curl, client non browser): passa.</li>
 * </ul>
 *
 * <p>
 * Rifiuto: 403 CSRF_ORIGIN_REJECTED nel formato comune degli errori.
 */
public class OriginCheckFilter extends OncePerRequestFilter {
	private static final Set<String> UNSAFE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");
	private static final String BEARER_PREFIX = "Bearer ";

	private final Set<String> allowedOrigins;

	public OriginCheckFilter(List<String> allowedOrigins) {
		this.allowedOrigins = allowedOrigins.stream()
				.map(OriginCheckFilter::normalize)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !UNSAFE_METHODS.contains(request.getMethod())
				|| !request.getRequestURI().startsWith("/api/");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (isAllowed(request)) {
			chain.doFilter(request, response);
			return;
		}
		SecurityConfig.writeError(response, HttpStatus.FORBIDDEN, ApiErrorCode.CSRF_ORIGIN_REJECTED,
				"Request origin not allowed");
	}

	private boolean isAllowed(HttpServletRequest request) {
		String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
			return true;
		}
		String origin = request.getHeader(HttpHeaders.ORIGIN);
		if (origin != null) {
			// "null" è l'origine opaca (iframe sandbox, file://, redirect): mai ammessa
			return allowedOrigins.contains(normalize(origin));
		}
		if (!usesSessionCookie(request)) {
			return true;
		}
		String referer = request.getHeader(HttpHeaders.REFERER);
		return referer != null && allowedOrigins.contains(originOf(referer));
	}

	private static boolean usesSessionCookie(HttpServletRequest request) {
		return WebUtils.getCookie(request, AuthCookies.ACCESS_COOKIE) != null
				|| WebUtils.getCookie(request, AuthCookies.REFRESH_COOKIE) != null;
	}

	/** {@code schema://host[:porta]} di un URL; stringa vuota se non è un URL assoluto. */
	private static String originOf(String url) {
		try {
			URI uri = URI.create(url);
			if (uri.getScheme() == null || uri.getHost() == null) {
				return "";
			}
			return normalize(uri.getScheme() + "://" + uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort()));
		} catch (IllegalArgumentException e) {
			return "";
		}
	}

	private static String normalize(String origin) {
		String value = origin.trim().toLowerCase(Locale.ROOT);
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}
}
