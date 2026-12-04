package com.gym.security;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Component;
import java.util.Date;

@Component
public class JwtUtil {
  // Lazima iwe ndefu - JJWT 0.9.1 inahitaji secret ndefu
  private static final String SECRET = "GymZanzibarSecretKeyZanzibarStoneTownForodhaniMjiniMagharibi2026GymZanzibarSecretKey1234567890";
  private static final long EXP = 1000L*60*60*24*7;

  public String generateToken(String phone, String role, String name){
    return Jwts.builder()
      .setSubject(phone)
      .claim("role", role)
      .claim("name", name)
      .setIssuedAt(new Date())
      .setExpiration(new Date(System.currentTimeMillis()+EXP))
      .signWith(SignatureAlgorithm.HS256, SECRET.getBytes())
      .compact();
  }

  public boolean validate(String token){
    try{
      Jwts.parser().setSigningKey(SECRET.getBytes()).parseClaimsJws(token);
      return true;
    }catch(Exception e){ return false; }
  }

  private Claims claims(String token){
    return Jwts.parser().setSigningKey(SECRET.getBytes()).parseClaimsJws(token).getBody();
  }

  public String getPhone(String token){ return claims(token).getSubject(); }
  public String getRole(String token){ return (String) claims(token).get("role"); }
  public String getName(String token){ return (String) claims(token).get("name"); }
}
