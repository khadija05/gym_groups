package com.gym.controller;

import com.gym.model.User;
import com.gym.repository.UserRepo;
import com.gym.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
// ❌ NIMETOА @CrossOrigin - Ndio iliyokuwa inasababisha kosa la allowedOrigins
public class AuthController {

  private final UserRepo users;
  private final PasswordEncoder encoder;
  private final JwtUtil jwtUtil;

  public AuthController(UserRepo users, PasswordEncoder encoder, JwtUtil jwtUtil) {
    this.users = users;
    this.encoder = encoder;
    this.jwtUtil = jwtUtil;
  }

  // ✅ RESET OWNER
  @GetMapping("/reset-owner")
  public Map<String, Object> resetOwner() {
    try {
      var opt = users.findByPhone("0770000000");
      User u;
      if (opt.isEmpty()) {
        u = new User();
        u.setFullName("Owner Zanzibar");
        u.setPhone("0770000000");
        u.setRole("OWNER");
        u.setStatus("ACTIVE");
        u.setGymId(0L);
      } else {
        u = opt.get();
      }
      u.setPassword(encoder.encode("owner123"));
      u.setRole("OWNER");
      u.setStatus("ACTIVE");
      users.save(u);
      return Map.of("status", "OK", "message", "Owner password imerudishwa kuwa owner123. Jaribu kuingia sasa.");
    } catch (Exception e) {
      e.printStackTrace();
      Map<String, Object> err = new HashMap<>();
      err.put("status", "ERROR");
      err.put("message", String.valueOf(e.getMessage()));
      return err;
    }
  }

  // ✅ LOGIN - Sasa inakubali SIMU au JINA (username)
  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Map<String, String> b) {
    try {
      String loginId = b.getOrDefault("phone", b.getOrDefault("username", "")).trim();
      // Kama frontend imetuma "username" badala ya "phone"
      if (loginId.isEmpty() && b.containsKey("username")) loginId = b.get("username").trim();
      if (loginId.isEmpty() && b.containsKey("phone")) loginId = b.get("phone").trim();

      String pass = b.getOrDefault("password", "").trim();

      if (loginId.isEmpty() || pass.isEmpty()) {
        return ResponseEntity.badRequest().body(Map.of("error", "Jaza Simu / Jina na Password"));
      }

      // 1. Jaribu kutafuta kwa Simu kwanza
      Optional<User> opt = users.findByPhone(loginId);

      // 2. Kama haikupatikana kwa Simu, jaribu kwa Jina (username)
      if (opt.isEmpty()) {
        // Kama UserRepo haina findByFullName, tumia findAll - itafanya kazi
        opt = users.findAll().stream()
          .filter(u -> u.getFullName() != null && u.getFullName().trim().equalsIgnoreCase(loginId))
          .findFirst();
      }

      if (opt.isEmpty()) {
        return ResponseEntity.status(401).body(Map.of("error", "Simu / Jina au Password si sahihi"));
      }

      User u = opt.get();
      String hash = u.getPassword();
      if (hash == null || hash.isEmpty()) {
        return ResponseEntity.status(401).body(Map.of("error", "Akaunti hii haina password. Wasiliana na Msimamizi."));
      }

      boolean ok = false;
      try {
        if (hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$")) {
          ok = encoder.matches(pass, hash);
        } else {
          ok = pass.equals(hash);
          if (ok) { u.setPassword(encoder.encode(pass)); users.save(u); }
        }
      } catch (Exception e) {
        ok = pass.equals(hash);
      }

      if (!ok) {
        return ResponseEntity.status(401).body(Map.of("error", "Simu / Jina au Password si sahihi"));
      }

      String token = jwtUtil.generate(u.getId(), u.getGymId() == null ? 0L : u.getGymId(), u.getRole(), u.getFullName());

      Map<String, Object> res = new HashMap<>();
      res.put("message", "Karibu!");
      res.put("token", token);
      res.put("id", u.getId());
      res.put("fullName", u.getFullName() == null ? "" : u.getFullName());
      res.put("phone", u.getPhone() == null ? "" : u.getPhone());
      res.put("role", u.getRole() == null ? "MEMBER" : u.getRole());
      res.put("gymId", u.getGymId() == null ? 0 : u.getGymId());
      res.put("status", u.getStatus() == null ? "ACTIVE" : u.getStatus());
      return ResponseEntity.ok(res);

    } catch (Exception e) {
      e.printStackTrace();
      return ResponseEntity.status(500).body(Map.of("error", "Internal Server Error: " + e.getMessage()));
    }
  }

  // ✅ REGISTER - Inakubali fullName na full_name, na gymId kama namba au maandishi
  @PostMapping("/register")
  public ResponseEntity<?> register(@RequestBody Map<String, Object> b) {
    try {
      String name = "";
      if (b.get("fullName") != null) name = String.valueOf(b.get("fullName")).trim();
      if (name.isEmpty() && b.get("full_name") != null) name = String.valueOf(b.get("full_name")).trim();

      String phone = b.get("phone") == null ? "" : String.valueOf(b.get("phone")).trim();
      String pass = b.get("password") == null ? "123456" : String.valueOf(b.get("password")).trim();

      Long gymId = 0L;
      try {
        if (b.get("gymId") != null) gymId = Long.parseLong(String.valueOf(b.get("gymId")));
      } catch (Exception ignored) {}

      if (name.isEmpty() || phone.isEmpty()) {
        return ResponseEntity.badRequest().body(Map.of("error", "Jaza Jina na Simu"));
      }
      if (users.findByPhone(phone).isPresent()) {
        return ResponseEntity.badRequest().body(Map.of("error", "Simu hii imeshatumika"));
      }

      User u = new User();
      u.setFullName(name);
      u.setPhone(phone);
      u.setPassword(encoder.encode(pass));
      u.setRole("MEMBER");
      u.setStatus("ACTIVE");
      u.setGymId(gymId);
      users.save(u);

      String token = jwtUtil.generate(u.getId(), gymId, "MEMBER", name);

      Map<String, Object> res = new HashMap<>();
      res.put("message", "✅ Akaunti imetengenezwa!");
      res.put("token", token);
      res.put("id", u.getId());
      res.put("fullName", name);
      res.put("phone", phone);
      res.put("role", "MEMBER");
      res.put("gymId", gymId);
      return ResponseEntity.ok(res);

    } catch (Exception e) {
      e.printStackTrace();
      return ResponseEntity.status(500).body(Map.of("error", "Imeshindikana: " + e.getMessage()));
    }
  }

  // ✅ ME
  @GetMapping("/me")
  public ResponseEntity<?> me(@RequestHeader(value = "Authorization", required = false) String auth) {
    try {
      if (auth == null || !auth.startsWith("Bearer ")) {
        return ResponseEntity.status(401).body(Map.of("error", "Huna Token"));
      }
      String token = auth.substring(7);
      if (!jwtUtil.validate(token)) {
        return ResponseEntity.status(401).body(Map.of("error", "Token si sahihi au ime-expire"));
      }
      Long uid = jwtUtil.getUserId(token);
      var opt = users.findById(uid);
      if (opt.isEmpty()) {
        return ResponseEntity.status(404).body(Map.of("error", "Mtumiaji hakupatikana"));
      }
      User u = opt.get();
      Map<String, Object> res = new HashMap<>();
      res.put("id", u.getId());
      res.put("fullName", u.getFullName() == null ? "" : u.getFullName());
      res.put("phone", u.getPhone() == null ? "" : u.getPhone());
      res.put("role", u.getRole() == null ? "MEMBER" : u.getRole());
      res.put("gymId", u.getGymId() == null ? 0 : u.getGymId());
      res.put("status", u.getStatus() == null ? "ACTIVE" : u.getStatus());
      res.put("tokenValid", true);
      return ResponseEntity.ok(res);
    } catch (Exception e) {
      return ResponseEntity.status(401).body(Map.of("error", "Token imeharibika"));
    }
  }
}
