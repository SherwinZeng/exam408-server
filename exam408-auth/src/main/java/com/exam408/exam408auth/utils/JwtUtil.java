package com.exam408.exam408auth.utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.sign-key}")
    private String signKey;

    @Value("${jwt.token-validity:7200}")
    private Long validity;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(signKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String userId, String username, String roleName, String roleCode) {
        return Jwts.builder()
                .claim("userId", userId)
                .claim("username", username)
                .claim("roleName", roleName)
                .claim("roleCode", roleCode)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + validity * 1000))
                .signWith(getKey())
                .compact();
    }
}
