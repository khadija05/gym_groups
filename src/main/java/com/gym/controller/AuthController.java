package com.gym.controller;
import com.gym.model.*;
import com.gym.repository.*;
import com.gym.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

  private final UserRepo users;
  private final PasswordEncoder encoder;
  private final JwtUtil jwtUtil;

  public AuthController(UserRepo u, PasswordEncoder e, JwtUtil j){
    this.users = u;
    this.encoder = e;
    this.jwtUtil = j;
  }

  // ✅ PUBLIC - bila Token
  @GetMapping("/ping")
  public Map<String,String> ping(){
    return Map.of("status","OK","message","Backend Ipo!");
  }

  // ✅ PUBLIC - bila Token
  @GetMapping("/login")
  public Map<String,String> testLogin(){
    return Map.of("status","OK","message","Backend Ipo!");
  }

  // ✅ PUBLIC - rudisha password ya Owner
  @GetMapping("/reset-owner")
  public Map<String,Object> resetOwner(){
    try{
      var opt = users.findByPhone("0770000000");
      User u;
      if(opt.isEmpty()){
        u = new User();
        u.setFullName("Owner Zanzibar");
        u.setPhone("0770000000");
        u.setRole("OWNER");
        u.setStatus("ACTIVE");
      } else {
        u = opt.get();
      }
      u.setPassword(encoder.encode("owner123"));
      u.setRole("OWNER");
      u.setStatus("ACTIVE");
      users.save(u);
      return Map.of("status","OK","message","Owner password imerudishwa kuwa owner123. Jaribu kuingia sasa.");
    }catch(Exception e){
      e.printStackTrace();
      Map<String,Object> err = new HashMap<>();
      err.put("status","ERROR");
      err.put("message", String.valueOf(e.getMessage()));
      err.put("cause", e.getClass().getSimpleName());
      return err;
    }
  }

  // ✅ LOGIN - inarudisha TOKEN
  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Map<String,String> b){
    try{
      String phone = b.getOrDefault("phone","").trim();
      String pass = b.getOrDefault("password","");
      if(phone.isEmpty() || pass.isEmpty()){
        return ResponseEntity.badRequest().body(Map.of("error","Jaza Simu na Password"));
      }
      var opt = users.findByPhone(phone);
      if(opt.isEmpty()){
        return ResponseEntity.status(401).body(Map.of("error","Simu au Password si sahihi"));
      }
      var u = opt.get();
      String hash = u.getPassword();
      if(hash == null || hash.isEmpty()){
        return ResponseEntity.status(401).body(Map.of("error","Akaunti hii haina password. Wasiliana na Msimamizi."));
      }
      boolean ok = false;
      try{
        if(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$")){
          ok = encoder.matches(pass, hash);
        } else {
          ok = pass.equals(hash);
          if(ok){ u.setPassword(encoder.encode(pass)); users.save(u); }
        }
      }catch(Exception e){ ok = pass.equals(hash); }
      if(!ok){
        return ResponseEntity.status(401).body(Map.of("error","Simu au Password si sahihi"));
      }

      // ✅ TENGENEZA TOKEN HAPA
      String token = jwtUtil.generate(u.getId(), u.getGymId()==null?0:u.getGymId(), u.getRole(), u.getFullName());

      Map<String,Object> res = new HashMap<>();
      res.put("message","Karibu!");
      res.put("token", token);
      res.put("id", u.getId());
      res.put("fullName", u.getFullName()==null?"":u.getFullName());
      res.put("phone", u.getPhone()==null?"":u.getPhone());
      res.put("role", u.getRole()==null?"MEMBER":u.getRole());
      res.put("gymId", u.getGymId()==null?0:u.getGymId());
      res.put("status", u.getStatus()==null?"ACTIVE":u.getStatus());
      return ResponseEntity.ok(res);
    }catch(Exception e){
      e.printStackTrace();
      Map<String,Object> err = new HashMap<>();
      err.put("error","Internal Server Error: " + e.getMessage());
      return ResponseEntity.status(500).body(err);
    }
  }

  // ✅ REGISTER - inarudisha TOKEN pia
  @PostMapping("/register")
  public ResponseEntity<?> register(@RequestBody Map<String,String> b){
    try{
      String name = b.getOrDefault("full_name", b.getOrDefault("fullName",""));
      String phone = b.getOrDefault("phone","").trim();
      String pass = b.getOrDefault("password","123456");
      if(name.isEmpty() || phone.isEmpty()){
        return ResponseEntity.badRequest().body(Map.of("error","Jaza Jina na Simu"));
      }
      if(users.findByPhone(phone).isPresent()){
        return ResponseEntity.badRequest().body(Map.of("error","Simu hii imeshatumika"));
      }
      User u = new User();
      u.setFullName(name);
      u.setPhone(phone);
      u.setPassword(encoder.encode(pass));
      u.setRole("MEMBER");
      u.setStatus("ACTIVE");
      users.save(u);

      String token = jwtUtil.generate(u.getId(), 0L, "MEMBER", name);

      Map<String,Object> res = new HashMap<>();
      res.put("message","✅ Akaunti imetengenezwa!");
      res.put("token", token);
      res.put("id", u.getId());
      res.put("fullName", name);
      res.put("phone", phone);
      res.put("role","MEMBER");
      return ResponseEntity.ok(res);
    }catch(Exception e){
      e.printStackTrace();
      return ResponseEntity.status(500).body(Map.of("error","Imeshindikana: " + e.getMessage()));
    }
  }

  // 🔒 PROTECTED - lazima uwe na Token ili uone hii
  @GetMapping("/me")
  public ResponseEntity<?> me(@RequestHeader(value="Authorization", required=false) String auth){
    try{
      if(auth==null || !auth.startsWith("Bearer ")){
        return ResponseEntity.status(401).body(Map.of("error","Huna Token"));
      }
      String token = auth.substring(7);
      if(!jwtUtil.validate(token)){
        return ResponseEntity.status(401).body(Map.of("error","Token si sahihi au ime-expire"));
      }
      Long uid = jwtUtil.getUserId(token);
      var opt = users.findById(uid);
      if(opt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error","Mtumiaji hakupatikana"));
      var u = opt.get();
      Map<String,Object> res = new HashMap<>();
      res.put("id", u.getId());
      res.put("fullName", u.getFullName()==null?"":u.getFullName());
      res.put("phone", u.getPhone()==null?"":u.getPhone());
      res.put("role", u.getRole()==null?"MEMBER":u.getRole());
      res.put("gymId", u.getGymId()==null?0:u.getGymId());
      res.put("status", u.getStatus()==null?"ACTIVE":u.getStatus());
      res.put("tokenValid", true);
      return ResponseEntity.ok(res);
    }catch(Exception e){
      return ResponseEntity.status(401).body(Map.of("error","Token imeharibika"));
    }
  }
}
