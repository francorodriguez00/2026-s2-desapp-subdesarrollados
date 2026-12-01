package com.furbo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.SignatureException;
import io.jsonwebtoken.UnsupportedJwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class JwtServiceImpl implements JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtServiceImpl.class);

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms:3600000}")
    private long expirationMs;

    @Value("${jwt.max-session-ms:28800000}")
    private long maxSessionMs;

    @Override
    public String generateToken(String email) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setSubject(email)
                .setIssuedAt(new Date(now))
                .claim("sessionStart", now)
                .setExpiration(new Date(now + expirationMs))
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }

    public String refreshToken(String token) {
        Claims claims = getClaims(token);
        long now = System.currentTimeMillis();
        Long sessionStart = claims.get("sessionStart", Long.class);
        if (sessionStart == null) {
            sessionStart = claims.getIssuedAt() != null ? claims.getIssuedAt().getTime() : now;
        }
        if (now - sessionStart > maxSessionMs) {
            throw new IllegalStateException("Máximo absoluto de sesión superado");
        }
        String email = claims.getSubject();
        return Jwts.builder()
                .setSubject(email)
                .setIssuedAt(new Date(now))
                .claim("sessionStart", sessionStart)
                .setExpiration(new Date(now + expirationMs))
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }

    @Override
    public boolean validateToken(String token) {
        try {
            Jwts.parser().setSigningKey(secret).parseClaimsJws(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("Token JWT rechazado: expirado");
        } catch (SignatureException e) {
            log.warn("Token JWT rechazado: firma inválida");
        } catch (MalformedJwtException e) {
            log.warn("Token JWT rechazado: malformado");
        } catch (UnsupportedJwtException e) {
            log.warn("Token JWT rechazado: no soportado");
        } catch (IllegalArgumentException e) {
            log.warn("Token JWT rechazado: vacío o ilegal");
        } catch (Exception e) {
            log.warn("Token JWT rechazado: error desconocido ({})", e.getMessage());
        }
        return false;
    }

    @Override
    public String getEmailFromToken(String token) {
        return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody().getSubject();
    }

    public Claims getClaims(String token) {
        return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
    }
}
