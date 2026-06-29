package com.example.expensetracker.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.function.Function;

/**
 * The "wristband machine". It does three things:
 *   1. generateToken  – stamp a new JWT for a user who just logged in
 *   2. extractUsername – read the email back out of a token
 *   3. isTokenValid    – check the token is genuine (right signature) and not expired
 *
 * A JWT is just a signed string: header.payload.signature. The signature is made
 * with our secret key, so nobody can forge or tamper with a token without it.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {
        // Turn the text secret into a cryptographic key for signing.
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /** Create a signed token whose "subject" is the user's email, with their role as a claim. */
    public String generateToken(UserDetails user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(user.getUsername())                 // who the token is for (the email)
                .claim("roles", user.getAuthorities().toString())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)                        // sign it with our secret
                .compact();
    }

    /** Read the email (subject) out of a token. */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /** A token is valid if it's for this user AND it hasn't expired. */
    public boolean isTokenValid(String token, UserDetails user) {
        String email = extractUsername(token);
        return email.equals(user.getUsername()) && !isExpired(token);
    }

    private boolean isExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)         // throws if the signature is wrong/tampered
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return resolver.apply(claims);
    }
}
