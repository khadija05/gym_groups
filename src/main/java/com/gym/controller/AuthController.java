package com.gym.controller;
import com.gym.model.*;
import com.gym.repository.*;
import jakarta.annotation.PostConstruct;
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

  public AuthController(UserRepo u, PasswordEncoder e){ this.users=u; this.encoder=e; }

  @PostConstruct
  public void seedOwner(){
    try{
      if(users.findByPhone("0770000000").isPresent()){
        System.out.println("✅ OWNER ALREADY EXISTS");
        return;
      }
      User o = new User();
      o.setFullName("Owner Zanzibar");
      o.setPhone("0770000000");
      o.setPassword(encoder.encode("owner123"));
      o.setRole("OWNER");
      o.setStatus("ACTIVE");
      users.save(o);
      System.out.println("✅ OWNER SEEDED");
    }catch(Exception e){
      System.out.println("SEED OWNER ERROR: " + e.getMessage());
      e.printStackTrace();
    }
  }

  @GetMapping("/login")
  public Map<String,String> testLogin(){
    return Map.of("status","OK","message","Backend Ipo!");
  }

  // ✅ Endpoint ya kurekebisha Owner akishindwa kuingia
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
      return Map.of("status","ERROR","message", String.valueOf(e.getMessage()));
    }
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Map<String,String> b){
    try{
      String phone = b.getOrDefault("phone","").trim();
      String pass = b.getOrDefault("password","");
      System.out.println("LOGIN ATTEMPT phone=" + phone);
      if(phone.isEmpty() || pass.isEmpty()){
        return ResponseEntity.badRequest().body(Map.of("error","Jaza Simu na Password"));
      }
      var opt = users.findByPhone(phone);
      if(opt.isEmpty()){
        System.out.println("LOGIN FAIL: user not found " + phone);
        return ResponseEntity.status(401).body(Map.of("error","Simu au Password si sahihi"));
      }
      var u = opt.get();
      String hash = u.getPassword();
      if(hash == null || hash.isEmpty()){
        System.out.println("LOGIN FAIL: password is null for " + phone);
        return ResponseEntity.status(401).body(Map.of("error","Akaunti hii haina password. Wasiliana na Msimamizi."));
      }
      boolean ok = false;
      try{
        // Kama password ni BCrypt
        if(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$")){
          ok = encoder.matches(pass, hash);
        } else {
          // Kama password ya zamani ilikuwa plain text
          ok = pass.equals(hash);
          if(ok){
            // Boresha mara moja kuwa BCrypt
            u.setPassword(encoder.encode(pass));
            users.save(u);
          }
        }
      }catch(Exception e){
        System.out.println("PASSWORD CHECK ERROR: " + e.getMessage());
        ok = pass.equals(hash);
      }
      if(!ok){
        System.out.println("LOGIN FAIL: wrong password for " + phone);
        return ResponseEntity.status(401).body(Map.of("error","Simu au Password si sahihi"));
      }
      // ✅ MUHIMU: Map.of hairuhusu null - tumia HashMap
      Map<String,Object> res = new HashMap<>();
      res.put("message","Karibu!");
      res.put("id", u.getId());
      res.put("fullName", u.getFullName()==null?"":u.getFullName());
      res.put("full_name", u.getFullName()==null?"":u.getFullName());
      res.put("phone", u.getPhone()==null?"":u.getPhone());
      res.put("role", u.getRole()==null?"MEMBER":u.getRole());
      res.put("gymId", u.getGymId()==null?0:u.getGymId());
      res.put("gym_id", u.getGymId()==null?0:u.getGymId());
      res.put("status", u.getStatus()==null?"ACTIVE":u.getStatus());
      System.out.println("LOGIN SUCCESS " + phone + " role=" + u.getRole());
      return ResponseEntity.ok(res);
    }catch(Exception e){
      System.out.println("LOGIN 500 ERROR: " + e.getMessage());
      e.printStackTrace();
      Map<String,Object> err = new HashMap<>();
      err.put("error","Internal Server Error: " + e.getMessage());
      return ResponseEntity.status(500).body(err);
    }
  }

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
      if(b.get("gymId") != null){
        try{ u.setGymId(Long.valueOf(b.get("gymId"))); }catch(Exception ignored){}
      }
      users.save(u);
      Map<String,Object> res = new HashMap<>();
      res.put("message","✅ Akaunti imetengenezwa!");
      res.put("id", u.getId());
      res.put("role","MEMBER");
      return ResponseEntity.ok(res);
    }catch(Exception e){
      e.printStackTrace();
      Map<String,Object> err = new HashMap<>();
      err.put("error","Imeshindikana: " + e.getMessage());
      return ResponseEntity.status(500).body(err);
    }
  }
}
