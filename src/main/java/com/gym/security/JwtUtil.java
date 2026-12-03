package com.gym.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

  // ✅ Secret - lazima iwe ndefu (zaidi ya 32 chars)
  private final String SECRET = "gym-zanzibar-super-secret-key-2026-gym-zanzibar-1234567890";
  private final Key key = Keys.hmacShaKeyFor(SECRET.getBytes());
  private final long EXPIRATION = 1000L * 60 * 60 * 24 * 7; // siku 7

  // ✅ HII NDIO ILIKOSEKANA - AuthController inaiita hivi:
  // jwtUtil.generateToken(phone, role, fullName)
  public String generateToken(String phone, String role, String fullName) {
    return Jwts.builder()
      .setSubject(phone)
      .claim("phone", phone)
      .claim("role", role)
      .claim("fullName", fullName)
      .setIssuedAt(new Date())
      .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
      .signWith(key, SignatureAlgorithm.HS256)
      .compact();
  }

  // ✅ Kama kuna code ya zamani inaiita na param 1 tu
  public String generateToken(String phone) {
    return generateToken(phone, "MEMBER", "");
  }

  public String extractPhone(String token) {
    try {
      return Jwts.parserBuilder().setSigningKey(key).build()
        .parseClaimsJws(token).getBody().getSubject();
    } catch (Exception e) { return null; }
  }

  public String extractRole(String token) {
    try {
      Object r = Jwts.parserBuilder().setSigningKey(key).build()
        .parseClaimsJws(token).getBody().get("role");
      return r == null ? "MEMBER" : String.valueOf(r);
    } catch (Exception e) { return "MEMBER"; }
  }

  public boolean validateToken(String token) {
    try {
      Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
      return true;
    } catch (Exception e) { return false; }
  }
}
