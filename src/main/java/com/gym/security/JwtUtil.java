package com.gym.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {
  @Value("${jwt.secret:GymZanzibarSecretKey2026SuperStrong1234567890GymZanzibar}")
  private String secret;
  @Value("${jwt.expiration:86400000}")
  private long expiration;

  private SecretKey key(){
    String s = (secret == null || secret.length() < 32)
      ? "GymZanzibarSecretKey2026SuperStrong1234567890GymZanzibar" : secret;
    return Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8));
  }

  // ✅ generate(Long, Long, String, String) - Sawa na AuthController
  public String generate(Long userId, Long gymId, String role, String fullName){
    return Jwts.builder()
      .subject(String.valueOf(userId == null ? 0 : userId))
      .claim("role", role == null ? "MEMBER" : role)
      .claim("gymId", gymId == null ? 0 : gymId)
      .claim("name", fullName == null ? "" : fullName)
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + expiration))
      .signWith(key())
      .compact();
  }
  public boolean validate(String token){
    try{ Jwts.parser().verifyWith(key()).build().parseSignedClaims(token); return true; }
    catch(Exception e){ return false; }
  }
  public Long getUserId(String token){
    try{ return Long.parseLong(Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().getSubject()); }
    catch(Exception e){ return 0L; }
  }
  public String getRole(String token){
    try{ Object r = Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().get("role"); return r == null ? "MEMBER" : String.valueOf(r); }
    catch(Exception e){ return "MEMBER"; }
  }
  public Long getGymId(String token){
    try{ Object g = Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().get("gymId"); return g == null ? 0L : Long.parseLong(String.valueOf(g)); }
    catch(Exception e){ return 0L; }
  }
}
