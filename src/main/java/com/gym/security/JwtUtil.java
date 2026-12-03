package com.gym.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {

  // ✅ Secret - lazima iwe ndefu (zaidi ya 32 chars) kwa 0.12.6
  private final String SECRET = "gym-zanzibar-super-secret-key-2026-gym-zanzibar-1234567890-gym-zanzibar";
  private final SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes());
  private final long EXPIRATION = 1000L * 60 * 60 * 24 * 7; // siku 7

  // ✅ HII NDIO AuthController inaiita:
  // jwtUtil.generateToken(phone, role, fullName)
  public String generateToken(String phone, String role, String fullName) {
    return Jwts.builder()
      .subject(phone)
      .claim("phone", phone)
      .claim("role", role)
      .claim("fullName", fullName)
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + EXPIRATION))
      .signWith(key)
      .compact();
  }

  // ✅ Kama kuna code ya zamani inaiita na param 1 tu
  public String generateToken(String phone) {
    return generateToken(phone, "MEMBER", "");
  }

  public String extractPhone(String token) {
    try {
      return Jwts.parser().verifyWith(key).build()
        .parseSignedClaims(token).getPayload().getSubject();
    } catch (Exception e) { return null; }
  }

  public String extractRole(String token) {
    try {
      Object r = Jwts.parser().verifyWith(key).build()
        .parseSignedClaims(token).getPayload().get("role");
      return r == null ? "MEMBER" : String.valueOf(r);
    } catch (Exception e) { return "MEMBER"; }
  }

  public boolean validateToken(String token) {
    try {
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
      return true;
    } catch (Exception e) { return false; }
  }
}
