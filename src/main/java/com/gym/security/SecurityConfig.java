package com.gym.security;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  private final JwtFilter jwtFilter;
  public SecurityConfig(JwtFilter j){ this.jwtFilter = j; }

  @Bean public PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.csrf(csrf -> csrf.disable())
      .cors(cors -> cors.configurationSource(req -> {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of("*"));
        c.setAllowedMethods(List.of("*"));
        c.setAllowedHeaders(List.of("*"));
        c.setAllowCredentials(false);
        return c;
      }))
      .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      // ✅ HII NDIO FIX YA 403 - badala ya 403, rudisha 401 yenye ujumbe
      .exceptionHandling(e -> e
        .authenticationEntryPoint((req, res, ex) -> {
          res.setStatus(401);
          res.setContentType("application/json");
          res.getWriter().write("{\"error\":\"Huna Token. Tafadhali ingia kwanza.\"}");
        })
        .accessDeniedHandler((req, res, ex) -> {
          res.setStatus(403);
          res.setContentType("application/json");
          res.getWriter().write("{\"error\":\"Huna ruhusa ya kufanya hivi.\"}");
        })
      )
      .authorizeHttpRequests(a -> a
        .requestMatchers(
          "/",
          "/api/ping",
          "/api/auth/**",
          "/*.html", "/*.css", "/*.js", "/*.png", "/*.jpg",
          "/index.html", "/login.html"
        ).permitAll()
        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
        .anyRequest().authenticated()
      )
      .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }
}
