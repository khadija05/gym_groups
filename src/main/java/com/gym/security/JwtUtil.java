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
  private static final String SECRET = "GymZanzibarSecretKeyZanzibarStoneTownForodhaniMjiniMagharibi2026GymZanzibarSecretKey1234567890";
  private static final long EXP = 1000L*60*60*24*7;

  private SecretKey key(){
    return Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
  }

  public String generateToken(String phone, String role, String name){
    return Jwts.builder()
      .subject(phone)
      .claim("role", role)
      .claim("name", name)
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis()+EXP))
      .signWith(key())
      .compact();
  }

  public boolean validate(String token){
    try{
      Jwts.parser().verifyWith(key()).build().parseSignedClaims(token);
      return true;
    }catch(Exception e){ return false; }
  }

  private Claims claims(String token){
    return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
  }

  public String getPhone(String token){ return claims(token).getSubject(); }
  public String getRole(String token){ return claims(token).get("role", String.class); }
  public String getName(String token){ return claims(token).get("name", String.class); }
}
