package com.gym.controller;
import com.gym.model.*;
import com.gym.repository.*;
import com.gym.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Map;

@RestController @RequestMapping("/api/auth")
public class AuthController {
  private final UserRepo users; private final JwtUtil jwtUtil;
  public AuthController(UserRepo u, JwtUtil j){ this.users=u; this.jwtUtil=j; }

  @PostMapping("/register")
  public ResponseEntity<?> register(@RequestBody Map<String,String> b){
    String phone=b.getOrDefault("phone","").trim();
    String name=b.getOrDefault("full_name","").trim();
    String pass=b.getOrDefault("password","").trim();
    if(phone.isEmpty()||pass.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Jaza Simu na Password"));
    if(users.existsByPhone(phone)) return ResponseEntity.badRequest().body(Map.of("error","⚠️ Namba "+phone+" ishasajiliwa! Tumia namba nyingine."));
    User u=new User(); u.setFullName(name); u.setPhone(phone);
    u.setPasswordHash(new BCryptPasswordEncoder().encode(pass));
    u.setRole(b.getOrDefault("role","MEMBER"));
    u.setStatus("PENDING");
    try{ u.setGymId(Long.valueOf(b.getOrDefault("gymId","0"))); }catch(Exception ignored){ u.setGymId(0L); }
    users.save(u);
    return ResponseEntity.ok(Map.of("message","✅ Umesajiliwa! Subiri Admin wa Gym yako akukubali ndipo uweze kuingia."));
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Map<String,String> b){
    String phone=b.getOrDefault("phone","").trim();
    var opt=users.findByPhone(phone);
    if(opt.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","⚠️ Namba hii haijasajiliwa! Jijisajili kwanza."));
    User u=opt.get();
    if(!new BCryptPasswordEncoder().matches(b.getOrDefault("password",""), u.getPasswordHash()))
      return ResponseEntity.badRequest().body(Map.of("error","⚠️ Password si sahihi!"));
    if("PENDING".equalsIgnoreCase(u.getStatus()))
      return ResponseEntity.status(403).body(Map.of("error","⏳ Akaunti yako bado haijakubaliwa na Admin. Subiri akukubali kama mteja wake."));
    if("REJECTED".equalsIgnoreCase(u.getStatus())||"BLOCKED".equalsIgnoreCase(u.getStatus()))
      return ResponseEntity.status(403).body(Map.of("error","⛔ Akaunti yako imekataliwa na Admin. Wasiliana na Admin wa Gym yako."));
    String token=jwtUtil.generateToken(u.getPhone(), u.getRole(), u.getFullName());
    return ResponseEntity.ok(Map.of("token",token,"role",u.getRole(),"fullName",u.getFullName(),"phone",u.getPhone(),"gymId",String.valueOf(u.getGymId()==null?0:u.getGymId())));
  }
}
