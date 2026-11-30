package com.gym.controller;
import com.gym.model.*; import com.gym.repository.*;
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

  // Tengeneza Owner wa kwanza mara moja tu
  @PostConstruct public void seedOwner(){
    if(users.findByPhone("0770000000").isPresent()) return;
    User o = new User();
    o.setFullName("Owner Zanzibar");
    o.setPhone("0770000000");
    o.setPassword(encoder.encode("owner123"));
    o.setRole("OWNER");
    o.setStatus("ACTIVE");
    o.setGymId(null);
    users.save(o);
  }

  // LOGIN - hii ndiyo Frontend inaita
  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Map<String,String> b){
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
    // Password iko kwenye password au passwordHash - zote ni sawa sasa
    String hash = u.getPassword() != null ? u.getPassword() : u.getPasswordHash();
    if(hash == null || !encoder.matches(pass, hash)){
      return ResponseEntity.status(401).body(Map.of("error","Simu au Password si sahihi"));
    }
    return ResponseEntity.ok(Map.of(
      "message","Karibu!",
      "id", u.getId(),
      "fullName", u.getFullName(),
      "full_name", u.getFullName(),
      "phone", u.getPhone(),
      "role", u.getRole(),
      "gymId", u.getGymId() == null ? 0 : u.getGymId(),
      "gym_id", u.getGymId() == null ? 0 : u.getGymId(),
      "status", u.getStatus()
    ));
  }

  // REGISTER - kwa Member kujisajili mwenyewe
  @PostMapping("/register")
  public ResponseEntity<?> register(@RequestBody Map<String,String> b){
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
    return ResponseEntity.ok(Map.of("message","✅ Akaunti imetengenezwa!", "id", u.getId(), "role", "MEMBER"));
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(@RequestParam String phone){
    var opt = users.findByPhone(phone);
    if(opt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error","Hayajapatikana"));
    var u = opt.get();
    return ResponseEntity.ok(Map.of("id",u.getId(),"fullName",u.getFullName(),"phone",u.getPhone(),"role",u.getRole(),"gymId",u.getGymId()==null?0:u.getGymId()));
  }
}
