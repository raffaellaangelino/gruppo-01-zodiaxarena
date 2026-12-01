package com.l9_anagrams.auth.jwt;

import java.time.Duration;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.l9_anagrams.auth.config.JwtProperties;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
	private final SecretKey key;
	private final Duration accessTtl;

	public JwtService(JwtProperties prop) {
		this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(prop.secretKey()));
		this.accessTtl = prop.accessTtl();
	}

	public String generateToken(UserDetails user) {
		Date now = new Date();
		return Jwts.builder()
				.subject(user.getUsername())
				.issuedAt(now)
				.expiration(new Date(now.getTime() + accessTtl.toMillis()))
				.signWith(key)
				.compact();
	}

	/** Secondi di validità dell'access token: il campo "expiresIn" delle risposte di autenticazione. */
	public long accessTtlSeconds() {
		return accessTtl.toSeconds();
	}

	public String extractUsername(String token) {
		return Jwts.parser().verifyWith(key).build()
				.parseSignedClaims(token).getPayload().getSubject();
	}
}
