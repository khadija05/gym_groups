package com.gym.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {
  private final Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
  private final long EXP = 1000L*60*60*24*7;

  public String generateToken(String phone, String role, String name){
    return Jwts.builder()
      .setSubject(phone)
      .claim("role", role)
      .claim("name", name)
      .setIssuedAt(new Date())
      .setExpiration(new Date(System.currentTimeMillis()+EXP))
      .signWith(key).compact();
  }
  public boolean validate(String token){
    try{ Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token); return true; }catch(Exception e){ return false; }
  }
  private Claims claims(String token){ return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody(); }
  public String getPhone(String token){ return claims(token).getSubject(); }
  public String getRole(String token){ return (String) claims(token).get("role"); }
  public String getName(String token){ return (String) claims(token).get("name"); }
}
