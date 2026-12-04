package com.gym.controller;
import com.gym.model.*;
import com.gym.repository.*;
import com.gym.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
// ✅ HAKUNA @CrossOrigin HAPA TENA - HII NDIO ILIYOKUWA INALETA ERROR YA allowCredentials
public class AuthController {
  private final UserRepo users;
  private final JwtUtil jwtUtil;
  public AuthController(UserRepo u, JwtUtil j){ this.users=u; this.jwtUtil=j; }

  // ✅ Ping - kujua kama Backend ipo
  @GetMapping("/ping")
  public Map<String,String> ping(){
    return Map.of("status","OK","message","Backend Ipo!");
  }

  // ✅ Reset Owner - inamrudisha Owner kuwa ACTIVE + owner123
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
      } else {
        u = opt.get();
      }
      u.setPasswordHash(new BCryptPasswordEncoder().encode("owner123"));
      u.setRole("OWNER");
      u.setStatus("ACTIVE"); // ✅ LAZIMA ACTIVE - sio PENDING, vinginevyo login itakataa
      u.setGymId(0L);
      users.save(u);
      return Map.of("status","OK","message","Owner password imerudishwa kuwa owner123. Jaribu kuingia sasa.");
    }catch(Exception e){
      e.printStackTrace();
      Map<String,Object> err = new HashMap<>();
      err.put("status","ERROR");
      err.put("message", String.valueOf(e.getMessage()));
      return err;
    }
  }

  @PostMapping("/register")
  public ResponseEntity<?> register(@RequestBody Map<String,String> b){
    String phone = b.getOrDefault("phone","").trim();
    String name = b.getOrDefault("fullName", b.getOrDefault("full_name","")).trim();
    String pass = b.getOrDefault("password","").trim();
    if(phone.isEmpty() || pass.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Jaza Simu na Password"));
    if(users.existsByPhone(phone)) return ResponseEntity.badRequest().body(Map.of("error","Namba "+phone+" ishasajiliwa! Tumia namba nyingine."));
    User u = new User();
    u.setFullName(name);
    u.setPhone(phone);
    u.setPasswordHash(new BCryptPasswordEncoder().encode(pass));
    u.setRole(b.getOrDefault("role","MEMBER"));
    u.setStatus("ACTIVE"); // ✅ Imebadilishwa kutoka PENDING kwenda ACTIVE ili uweze kuingia mara moja
    try{ u.setGymId(Long.valueOf(b.getOrDefault("gymId","0"))); }catch(Exception ignored){ u.setGymId(0L); }
    users.save(u);
    return ResponseEntity.ok(Map.of("message","Umesajiliwa! Ingia sasa."));
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Map<String,String> b){
    String phone = b.getOrDefault("phone","").trim();
    var opt = users.findByPhone(phone);
    if(opt.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Namba hii haijasajiliwa! Jijisajili kwanza."));
    User u = opt.get();
    if(!new BCryptPasswordEncoder().matches(b.getOrDefault("password",""), u.getPasswordHash()))
      return ResponseEntity.badRequest().body(Map.of("error","Password si sahihi!"));
    if("PENDING".equalsIgnoreCase(u.getStatus()))
      return ResponseEntity.status(403).body(Map.of("error","Akaunti yako bado haijakubaliwa na Admin. Subiri akukubali."));
    if("REJECTED".equalsIgnoreCase(u.getStatus()) || "BLOCKED".equalsIgnoreCase(u.getStatus()))
      return ResponseEntity.status(403).body(Map.of("error","Akaunti yako imekataliwa na Admin."));
    String token = jwtUtil.generateToken(u.getPhone(), u.getRole(), u.getFullName());
    return ResponseEntity.ok(Map.of("token",token,"role",u.getRole(),"fullName",u.getFullName(),"phone",u.getPhone(),"gymId",String.valueOf(u.getGymId()==null?0:u.getGymId())));
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(@RequestHeader(value="Authorization", required=false) String auth){
    if(auth==null || !auth.startsWith("Bearer ")) return ResponseEntity.status(401).body(Map.of("error","Huna Token"));
    String token = auth.substring(7);
    if(!jwtUtil.validate(token)) return ResponseEntity.status(401).body(Map.of("error","Token si sahihi"));
    String phone = jwtUtil.getPhone(token);
    var opt = users.findByPhone(phone);
    if(opt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error","Mtumiaji hakupatikana"));
    var u = opt.get();
    return ResponseEntity.ok(Map.of("fullName",u.getFullName(),"phone",u.getPhone(),"role",u.getRole(),"gymId",String.valueOf(u.getGymId()==null?0:u.getGymId()),"status",u.getStatus()));
  }
}
