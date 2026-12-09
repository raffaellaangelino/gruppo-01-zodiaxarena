package com.l9_anagrams.auth.jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.l9_anagrams.auth.config.JwtProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/** Emissione e verifica degli access token JWT, firmati HMAC. */
@Service
public class JwtService {
	/** Claim con l'identificativo della sessione ({@code RefreshToken.sessionId}). */
	public static final String SESSION_CLAIM = "sid";
	/** Claim informativo per il client: il server legge sempre il ruolo dal database. */
	public static final String ADMIN_CLAIM = "admin";
	public static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

	private final SecretKey key;
	private final Duration accessTtl;

	public JwtService(JwtProperties prop) {
		this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(prop.secretKey()));
		this.accessTtl = prop.accessTtl();
	}

	public String generateToken(UserDetails user) {
		return generateToken(user, null);
	}

	/**
	 * Access token della sessione indicata.
	 *
	 * @param sessionId claim {@code sid}; {@code null} ammesso, e allora il claim manca
	 */
	public String generateToken(UserDetails user, String sessionId) {
		Date now = new Date();
		var builder = Jwts.builder()
				.subject(user.getUsername())
				.claim(ADMIN_CLAIM, isAdmin(user))
				.issuedAt(now)
				.expiration(new Date(now.getTime() + accessTtl.toMillis()));
		if (sessionId != null) {
			builder.claim(SESSION_CLAIM, sessionId);
		}
		return builder.signWith(key).compact();
	}

	/** Vero se l'utente ha il ruolo ADMIN. */
	public static boolean isAdmin(UserDetails user) {
		return user.getAuthorities().stream().anyMatch(a -> ADMIN_AUTHORITY.equals(a.getAuthority()));
	}

	/** Secondi di validità dell'access token: il campo {@code expiresIn} delle risposte di autenticazione. */
	public long accessTtlSeconds() {
		return accessTtl.toSeconds();
	}

	/**
	 * Dati dell'access token che servono al filtro.
	 *
	 * @param username  il subject, cioè l'email
	 * @param issuedAt  {@code null} se il token non ha {@code iat}
	 * @param sessionId {@code null} per i token emessi senza sessione
	 */
	public record AccessClaims(String username, Instant issuedAt, String sessionId) {
	}

	public String extractUsername(String token) {
		return parse(token).username();
	}

	/**
	 * Verifica firma e scadenza.
	 *
	 * @throws JwtException se il token non è valido o è scaduto
	 */
	public AccessClaims parse(String token) {
		Claims claims = Jwts.parser().verifyWith(key).build()
				.parseSignedClaims(token).getPayload();
		return new AccessClaims(claims.getSubject(),
				claims.getIssuedAt() != null ? claims.getIssuedAt().toInstant() : null,
				claims.get(SESSION_CLAIM, String.class));
	}
}
