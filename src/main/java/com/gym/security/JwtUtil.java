package com.gym.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {

  private final String SECRET = "gym-zanzibar-super-secret-key-2026-gym-zanzibar-1234567890-gym-zanzibar";
  private final SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes());
  private final long EXPIRATION = 1000L * 60 * 60 * 24 * 7; // siku 7

  // ✅ AuthController: generateToken(phone, role, fullName)
  public String generateToken(String phone, String role, String fullName) {
    return Jwts.builder()
      .subject(phone)
      .claim("phone", phone)
      .claim("role", role)
      .claim("fullName", fullName)
      .claim("name", fullName)
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + EXPIRATION))
      .signWith(key)
      .compact();
  }

  public String generateToken(String phone) {
    return generateToken(phone, "MEMBER", "");
  }

  // ✅ JwtFilter: validate(token)
  public boolean validate(String token) {
    return validateToken(token);
  }

  public boolean validateToken(String token) {
    try {
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
      return true;
    } catch (Exception e) { return false; }
  }

  // ✅ JwtFilter: getUserId(token) -> hapa ni phone (subject)
  public String getUserId(String token) {
    return extractPhone(token);
  }

  public String extractPhone(String token) {
    try {
      return Jwts.parser().verifyWith(key).build()
        .parseSignedClaims(token).getPayload().getSubject();
    } catch (Exception e) { return null; }
  }

  // ✅ JwtFilter: getRole(token)
  public String getRole(String token) {
    return extractRole(token);
  }

  public String extractRole(String token) {
    try {
      Object r = Jwts.parser().verifyWith(key).build()
        .parseSignedClaims(token).getPayload().get("role");
      return r == null ? "MEMBER" : String.valueOf(r);
    } catch (Exception e) { return "MEMBER"; }
  }

  // ✅ JwtFilter: getName(token)
  public String getName(String token) {
    try {
      Object n = Jwts.parser().verifyWith(key).build()
        .parseSignedClaims(token).getPayload().get("fullName");
      return n == null ? "" : String.valueOf(n);
    } catch (Exception e) { return ""; }
  }

  public String extractName(String token) {
    return getName(token);
  }
}
