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
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {

    // ❌ USIWEKE CORS HAPA - Imeshamishwa kwenye SecurityConfig
    // Kama ulikuwa na response.setHeader("Access-Control...") hapa, imeondolewa

    // Ruhusu OPTIONS (preflight) kupita bila Token
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
      chain.doFilter(request, response);
      return;
    }

    String path = request.getRequestURI();

    // Ruhusu Auth na static files bila Token
    if (path.startsWith("/api/auth/") || path.endsWith(".html") || path.endsWith(".css") || path.endsWith(".js") || path.equals("/")) {
      chain.doFilter(request, response);
      return;
    }

    String auth = request.getHeader("Authorization");
    if (auth != null && auth.startsWith("Bearer ")) {
      String token = auth.substring(7);
      try {
        if (jwtUtil.validate(token)) {
          Long userId = jwtUtil.getUserId(token);
          String role = jwtUtil.getRole(token);
          String name = jwtUtil.getName(token);
          var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
          var authToken = new UsernamePasswordAuthenticationToken(userId, null, authorities);
          authToken.setDetails(name);
          SecurityContextHolder.getContext().setAuthentication(authToken);
        }
      } catch (Exception ignored) {}
    }

    chain.doFilter(request, response);
  }
}
