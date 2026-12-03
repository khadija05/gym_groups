package com.gym.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtFilter extends OncePerRequestFilter {

  @Autowired
  private JwtUtil jwtUtil;

  // ✅ HII NDIO INAYOZUIA FILTER KUZUIA LOGIN / REGISTER
  @Override
  protected boolean shouldNotFilter(HttpServletRequest req) {
    String path = req.getServletPath();
    return path.startsWith("/api/auth/");
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {

    String header = req.getHeader("Authorization");

    if (header != null && header.startsWith("Bearer ")) {
      String token = header.substring(7);
      try {
        if (jwtUtil.validate(token)) {
          String phone = jwtUtil.getUserId(token);
          String role = jwtUtil.getRole(token);
          String name = jwtUtil.getName(token);

          String roleName = role == null ? "MEMBER" : role;
          if (!roleName.startsWith("ROLE_")) roleName = "ROLE_" + roleName;

          UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken(
              phone,
              null,
              List.of(new SimpleGrantedAuthority(roleName))
            );

          auth.setDetails(name);
          SecurityContextHolder.getContext().setAuthentication(auth);
        }
      } catch (Exception e) {
        // token mbovu - acha aende kama guest, SecurityConfig itamzuia
      }
    }

    chain.doFilter(req, res);
  }
}
