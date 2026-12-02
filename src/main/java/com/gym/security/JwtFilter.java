package com.gym.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtFilter extends OncePerRequestFilter {

  private final JwtUtil jwtUtil;

  public JwtFilter(JwtUtil jwtUtil) {
    this.jwtUtil = jwtUtil;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {

    String path = req.getRequestURI();

    // ✅ Ruhusu hizi bila Token - HAKUNA CORS HAPA, HAKUNA allowedOrigins
    if (path.startsWith("/api/auth/")
        || path.equals("/api/ping")
        || path.equals("/ping")
        || path.equals("/")
        || path.endsWith(".html")
        || path.endsWith(".css")
        || path.endsWith(".js")
        || path.equals("/favicon.ico")) {
      chain.doFilter(req, res);
      return;
    }

    // ✅ Angalia Token
    String auth = req.getHeader("Authorization");
    if (auth != null && auth.startsWith("Bearer ")) {
      String token = auth.substring(7);
      try {
        if (jwtUtil.validate(token)) {
          String role = jwtUtil.getRole(token);
          Long userId = jwtUtil.getUserId(token);
          var authToken = new UsernamePasswordAuthenticationToken(
              String.valueOf(userId),
              null,
              List.of(new SimpleGrantedAuthority("ROLE_" + role))
          );
          SecurityContextHolder.getContext().setAuthentication(authToken);
        }
      } catch (Exception e) {
        // Token mbovu - acha SecurityConfig imrudishe 401, usivunje request
      }
    }

    chain.doFilter(req, res);
  }
}
