package com.furbo.security;

public interface JwtService {
    String generateToken(String email);
    String refreshToken(String token);
    boolean validateToken(String token);
    String getEmailFromToken(String token);
}
