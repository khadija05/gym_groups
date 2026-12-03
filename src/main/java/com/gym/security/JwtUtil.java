package com.gym.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

  private final SecretKey key = Keys.hmacShaKeyFor(
    "GymZanzibarSuperSecretKey2026GymZanzibarSuperSecretKey2026".getBytes(StandardCharsets.UTF_8)
  );

  private final long EXPIRATION = 1000L * 60 * 60 * 24 * 7; // siku 7

  // generate(Long, Long, String, String) - kama AuthController inavyotumia
  public String generate(Long userId, Long gymId, String role, String fullName) {
    return Jwts.builder()
      .subject(String.valueOf(userId))
      .claim("gymId", gymId)
      .claim("role", role)
      .claim("fullName", fullName)
      .claim("name", fullName)
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + EXPIRATION))
      .signWith(key)
      .compact();
  }

  public boolean validate(String token) {
    try {
      parse(token);
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  private Claims parse(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
  }

  public Long getUserId(String token) {
    return Long.parseLong(parse(token).getSubject());
  }

  public Long getGymId(String token) {
    Object v = parse(token).get("gymId");
    if (v == null) return 0L;
    return Long.parseLong(String.valueOf(v));
  }

  public String getRole(String token) {
    Object v = parse(token).get("role");
    return v == null ? "MEMBER" : String.valueOf(v);
  }

  // ✅ Hii ndio ilikosa - Sasa ipo
  public String getName(String token) {
    Object v = parse(token).get("name");
    if (v == null) v = parse(token).get("fullName");
    return v == null ? "" : String.valueOf(v);
  }

  public String getFullName(String token) {
    return getName(token);
  }
}
