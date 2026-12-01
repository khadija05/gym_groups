package com.gym.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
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
  public JwtFilter(JwtUtil j){ this.jwtUtil = j; }
  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    String path = req.getRequestURI();
    String method = req.getMethod();
    if("OPTIONS".equalsIgnoreCase(method)){ chain.doFilter(req, res); return; }
    if(path.equals("/") || path.equals("/index.html") || path.equals("/login.html") || path.equals("/api/ping") || path.startsWith("/api/auth/") || path.endsWith(".html") || path.endsWith(".css") || path.endsWith(".js") || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".ico") || path.equals("/favicon.ico")){
      chain.doFilter(req, res); return;
    }
    String auth = req.getHeader("Authorization");
    if(auth == null || !auth.startsWith("Bearer ")){
      res.setStatus(401); res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"Huna Token. Tafadhali ingia kwanza.\"}"); return;
    }
    String token = auth.substring(7);
    if(token == null || token.trim().isEmpty() || token.equals("null") || token.equals("undefined")){
      res.setStatus(401); res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"Token ni tupu. Ingia tena.\"}"); return;
    }
    try{
      if(!jwtUtil.validate(token)){
        res.setStatus(401); res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"Token si sahihi au ime-expire. Ingia tena.\"}"); return;
      }
      Long uid = jwtUtil.getUserId(token);
      String role = jwtUtil.getRole(token);
      Long gid = jwtUtil.getGymId(token);
      req.setAttribute("userId", uid);
      req.setAttribute("role", role == null ? "" : role.toLowerCase());
      req.setAttribute("gymId", gid);
      SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(uid, null, List.of(new SimpleGrantedAuthority("ROLE_" + (role == null || role.isEmpty() ? "MEMBER" : role.toUpperCase())))));
      chain.doFilter(req, res);
    }catch(Exception e){
      SecurityContextHolder.clearContext();
      res.setStatus(401); res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"Token imeharibika. Ingia tena.\"}");
    }
  }
}
