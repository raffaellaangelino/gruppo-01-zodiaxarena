package com.l9_anagrams.auth.ratelimit;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import com.l9_anagrams.auth.config.SecurityConfig;
import com.l9_anagrams.exception.ApiErrorCode;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Limite di richieste per IP su un endpoint pubblico (un metodo e un percorso) (B19).
 *
 * <p>
 * Al massimo {@code limit} richieste per IP in una finestra fissa di {@code window}. Oltre: 429
 * TOO_MANY_REQUESTS con l'header {@code Retry-After} (secondi alla fine della finestra). Ogni istanza ha i
 * suoi contatori: un endpoint non consuma il limite di un altro. Usato su
 * {@code GET /api/auth/nickname-available} e {@code POST /api/auth/password-reset}.
 *
 * <p>
 * IP del client: se la richiesta arriva da un indirizzo interno (nginx nella rete docker) si usa
 * {@code X-Real-IP}, che nginx sovrascrive sempre con l'indirizzo reale ({@code proxy_set_header X-Real-IP
 * $remote_addr}); altrimenti l'indirizzo della connessione. {@code X-Forwarded-For} non si usa: il client
 * può scriverci quello che vuole e nginx lo inoltra. Parametri e corpo della richiesta (nickname,
 * email) non vengono mai letti né registrati nei log.
 *
 * <p>
 * Contatori in memoria: valgono per una sola istanza del backend e si azzerano al riavvio.
 */
public class IpRateLimitFilter extends OncePerRequestFilter {
	public static final String NICKNAME_AVAILABLE_PATH = "/api/auth/nickname-available";
	public static final String PASSWORD_RESET_PATH = "/api/auth/password-reset";
	static final String REAL_IP_HEADER = "X-Real-IP";

	private final String method;
	private final String path;
	private final int limit;
	private final Duration window;
	private final Clock clock;
	private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();
	private volatile Instant lastPurge;

	public IpRateLimitFilter(String method, String path, int limit, Duration window, Clock clock) {
		this.method = method;
		this.path = path;
		this.limit = limit;
		this.window = window;
		this.clock = clock;
		this.lastPurge = clock.instant();
	}

	/** Finestra di un IP: inizio e richieste contate. */
	private record Window(Instant start, int count) {
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !method.equals(request.getMethod()) || !path.equals(request.getRequestURI());
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Instant now = clock.instant();
		purgeExpired(now);

		Window current = windows.compute(clientIp(request), (ip, previous) -> {
			if (previous == null || !now.isBefore(previous.start().plus(window))) {
				return new Window(now, 1);
			}
			return new Window(previous.start(), previous.count() + 1);
		});

		if (current.count() <= limit) {
			chain.doFilter(request, response);
			return;
		}
		long retryAfter = Math.max(1, Duration.between(now, current.start().plus(window)).toSeconds());
		response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter));
		SecurityConfig.writeError(response, HttpStatus.TOO_MANY_REQUESTS, ApiErrorCode.TOO_MANY_REQUESTS,
				"Too many requests, retry later");
	}

	/** {@code X-Real-IP} solo se la connessione viene da un proxy interno, altrimenti l'indirizzo remoto. */
	static String clientIp(HttpServletRequest request) {
		String remote = request.getRemoteAddr();
		String realIp = request.getHeader(REAL_IP_HEADER);
		if (realIp != null && !realIp.isBlank() && isInternal(remote)) {
			return realIp.trim();
		}
		return remote;
	}

	/** Loopback, reti private (10/8, 172.16/12, 192.168/16) e IPv6 locali: dove stanno i proxy. */
	private static boolean isInternal(String address) {
		try {
			// getByName su un indirizzo letterale non fa query DNS
			InetAddress inet = InetAddress.getByName(address);
			return inet.isLoopbackAddress() || inet.isSiteLocalAddress() || inet.isLinkLocalAddress()
					|| (inet.getAddress().length == 16 && (inet.getAddress()[0] & 0xFE) == 0xFC);
		} catch (UnknownHostException e) {
			return false;
		}
	}

	/** Una volta per finestra toglie i contatori scaduti: la mappa non cresce senza limite. */
	private void purgeExpired(Instant now) {
		if (now.isBefore(lastPurge.plus(window))) {
			return;
		}
		lastPurge = now;
		windows.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().start().plus(window)));
	}
}
