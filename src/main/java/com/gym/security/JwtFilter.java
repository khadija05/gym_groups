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

    // ✅ 1. OPTIONS - kwa CORS, ruhusu kila wakati (bila hii, Browser italeta 403)
    if("OPTIONS".equalsIgnoreCase(method)){
      chain.doFilter(req, res);
      return;
    }

    // ✅ 2. PUBLIC - hizi hazihitaji Token kabisa
    // MUHIMU: Lazima iwe startsWith("/api/auth/") sio equals - ili iruhusu login, register, reset-owner, ping, me zote
    if(
      path.equals("/") ||
      path.equals("/index.html") ||
      path.equals("/login.html") ||
      path.equals("/api/ping") ||
      path.startsWith("/api/auth/") ||
      path.endsWith(".html") || path.endsWith(".css") || path.endsWith(".js") ||
      path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".ico") ||
      path.equals("/favicon.ico")
    ){
      chain.doFilter(req, res);
      return;
    }

    // 🔒 3. PROTECTED - lazima iwe na Bearer Token
    String auth = req.getHeader("Authorization");
    if(auth == null || !auth.startsWith("Bearer ")){
      res.setStatus(401);
      res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"Huna Token. Tafadhali ingia kwanza.\"}");
      return;
    }

    String token = auth.substring(7);
    // Kama token ni "null" au tupu kutoka Frontend ya zamani
    if(token == null || token.trim().isEmpty() || token.equals("null") || token.equals("undefined")){
      res.setStatus(401);
      res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"Token ni tupu. Ingia tena.\"}");
      return;
    }

    try{
      if(!jwtUtil.validate(token)){
        res.setStatus(401);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"Token si sahihi au ime-expire. Ingia tena.\"}");
        return;
      }

      Long uid = jwtUtil.getUserId(token);
      String role = jwtUtil.getRole(token);
      Long gid = jwtUtil.getGymId(token);

      // Weka kwenye Request ili Controller ziweze kuzitumia
      req.setAttribute("userId", uid);
      req.setAttribute("user_id", uid);
      req.setAttribute("role", role == null ? "" : role.toLowerCase());
      req.setAttribute("gymId", gid);
      req.setAttribute("gym_id", gid);

      // Mwambia Spring Security huyu ni nani - bila hii, Spring itarudisha 403
      SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken(
          uid,
          null,
          List.of(new SimpleGrantedAuthority("ROLE_" + (role == null || role.isEmpty() ? "MEMBER" : role.toUpperCase())))
        )
      );

      chain.doFilter(req, res);

    }catch(Exception e){
      // ✅ KAMWE USIRUDISHE 500 KWA TOKEN MBAYA - RUDISHA 401
      SecurityContextHolder.clearContext();
      res.setStatus(401);
      res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"Token imeharibika. Ingia tena.\"}");
    }
  }
}
