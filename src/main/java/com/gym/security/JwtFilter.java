package com.gym.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class JwtFilter extends OncePerRequestFilter {
  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    try {
      // ✅ KWA SASA: Ruhusu kila kitu kipite - AuthController haitumii JWT
      // Baadaye ukitaka JWT, tutairudisha hapa
      chain.doFilter(req, res);
    } catch (Exception e) {
      System.out.println("JwtFilter ERR (ignored): " + e.getMessage());
      // ✅ MUHIMU: Kamwe usiuwe request - iruhusu iendelee
      try { chain.doFilter(req, res); } catch (Exception ignored) {}
    }
  }
}
