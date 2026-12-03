package com.gym.controller;
import com.gym.model.*; import com.gym.repository.*;
import org.springframework.http.ResponseEntity; import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.*;

@RestController @RequestMapping("/api")
public class DashboardController {
  private final UserRepo users; private final GymRepo gyms; private final MemberRepo members; private final PaymentRepo payments; private final AttendanceRepo attendance; private final WorkoutRepo workouts;
  public DashboardController(UserRepo u,GymRepo g,MemberRepo m,PaymentRepo p,AttendanceRepo a,WorkoutRepo w){ this.users=u; this.gyms=g; this.members=m; this.payments=p; this.attendance=a; this.workouts=w; }

  @GetMapping("/dashboard") public ResponseEntity<?> dash(){
    Map<String,Object> d=new HashMap<>();
    d.put("gyms", gyms.count()); d.put("members", members.count()); d.put("income", payments.sumAll()); d.put("today", attendance.countByDate(LocalDate.now()));
    var list=new ArrayList<Map<String,Object>>();
    for(var m: members.findAll()){
      Map<String,Object> x=new HashMap<>(); x.put("id",m.getId()); x.put("full_name",m.getFullName()); x.put("phone",m.getPhone()); x.put("plan",m.getPlan()); x.put("status",m.getDisplayStatus()); x.put("end_date",String.valueOf(m.getEndDate())); x.put("gymId",m.getGymId());
      // ✅ MALIPO YA KILA MEMBER + DENI
      long paid = payments.findAll().stream().filter(p->p.getMemberId()!=null && p.getMemberId().equals(m.getId())).mapToLong(p->p.getAmount()==null?0:p.getAmount()).sum();
      int expected = "Miezi 3".equals(m.getPlan()) ? 130000 : "Mwaka 1".equals(m.getPlan()) ? 400000 : 50000;
      x.put("paid", paid); x.put("expected", expected); x.put("balance", Math.max(0, expected - paid)); x.put("deni", Math.max(0, expected - paid));
      list.add(x);
    }
    d.put("list", list); d.put("workout","Pushups 3x10, Squats 3x12, Plank 1 min");
    return ResponseEntity.ok(d);
  }

  // ✅ MEMBER: Malipo yangu + Deni langu - Inatafuta kwa simu ya aliye-login
  @GetMapping("/my-payments") public ResponseEntity<?> myPayments(@RequestHeader(value="Authorization", required=false) String auth){
    try{
      // Tafuta member kwa phone ya user aliye-login - tunatumia /api/auth/me kupata phone, hapa tunarudisha zote na frontend inachuja
      var list=new ArrayList<Map<String,Object>>();
      for(var p: payments.findAll()){
        Map<String,Object> x=new HashMap<>(); x.put("id",p.getId()); x.put("member_id",p.getMemberId()); x.put("amount",p.getAmount()); x.put("plan",p.getPlan()); x.put("phone",p.getPhone()); x.put("status",p.getStatus()); x.put("date",String.valueOf(p.getCreatedAt()));
        list.add(x);
      }
      return ResponseEntity.ok(list);
    }catch(Exception e){ return ResponseEntity.status(500).body(Map.of("error",String.valueOf(e.getMessage()))); }
  }

  // ✅ MEMBER: Workout zangu
  @GetMapping("/my-workouts") public ResponseEntity<?> myWorkouts(){
    var list=new ArrayList<Map<String,Object>>();
    for(var w: workouts.findAll()){ Map<String,Object> x=new HashMap<>(); x.put("id",w.getId()); x.put("member_id",w.getMemberId()); x.put("plan_text",w.getPlanText()); list.add(x); }
    return ResponseEntity.ok(list);
  }

  @PostMapping("/pay") public ResponseEntity<?> pay(@RequestBody Map<String,Object> b){
    try{ Long mid=Long.valueOf(String.valueOf(b.get("member_id"))); Integer amt=Integer.valueOf(String.valueOf(b.get("amount")));
      var mOpt=members.findById(mid); if(mOpt.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Member hajapatikana"));
      var m=mOpt.get(); Payment p=new Payment(); p.setMemberId(mid); p.setGymId(m.getGymId()); p.setAmount(amt); p.setPlan("Mwezi 1"); p.setPhone(m.getPhone()); p.setGymName("Gym"); p.setStatus("PAID"); payments.save(p);
      LocalDate now=LocalDate.now(); if(m.getEndDate()!=null && m.getEndDate().isAfter(now)) m.setEndDate(m.getEndDate().plusDays(30)); else m.setEndDate(now.plusDays(30)); m.setStatus("ACTIVE"); members.save(m);
      return ResponseEntity.ok(Map.of("message","✅ Malipo yamepokelewa!")); }catch(Exception e){ return ResponseEntity.status(500).body(Map.of("error",String.valueOf(e.getMessage()))); }
  }

  @PostMapping("/workout") public ResponseEntity<?> workout(@RequestBody Map<String,Object> b){
    Workout w=new Workout(); w.setMemberId(Long.valueOf(String.valueOf(b.get("member_id")))); w.setPlanText(String.valueOf(b.get("plan_text"))); workouts.save(w);
    return ResponseEntity.ok(Map.of("message","✅ Workout imetumwa!"));
  }

  @PostMapping("/progress") public ResponseEntity<?> progress(@RequestBody Map<String,Object> b){
    var all=members.findAll(); if(!all.isEmpty()){ var m=all.get(all.size()-1); try{ m.setWeightStart(Double.valueOf(String.valueOf(b.get("weightStart")))); m.setWeightNow(Double.valueOf(String.valueOf(b.get("weightNow")))); m.setWeightGoal(Double.valueOf(String.valueOf(b.get("weightGoal")))); members.save(m); }catch(Exception ignored){} }
    return ResponseEntity.ok(Map.of("message","✅ Imehifadhiwa!"));
  }

  @PostMapping("/coach") public ResponseEntity<?> coach(@RequestBody Map<String,String> b){
    User u=new User(); u.setFullName(b.getOrDefault("full_name","Kocha")); u.setPhone(b.getOrDefault("phone","")); u.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(b.getOrDefault("password","123456"))); u.setRole("COACH"); u.setStatus("ACTIVE"); users.save(u);
    return ResponseEntity.ok(Map.of("message","✅ Kocha ameongezwa!"));
  }

  @PostMapping("/member") public ResponseEntity<?> addMember(@RequestBody Map<String,Object> b){
    try{
      Member m=new Member(); m.setFullName(String.valueOf(b.getOrDefault("full_name",""))); m.setPhone(String.valueOf(b.getOrDefault("phone",""))); m.setPlan(String.valueOf(b.getOrDefault("plan","Mwezi 1"))); m.setStatus("ACTIVE"); try{ m.setGymId(Long.valueOf(String.valueOf(b.getOrDefault("gymId","0")))); }catch(Exception ignored){ m.setGymId(0L); } m.setEndDate(LocalDate.now().plusDays(30)); members.save(m);
      // ✅ Pia mtengenezee akaunti ya ku-login kama MEMBER
      if(users.findByPhone(m.getPhone()).isEmpty()){
        User u=new User(); u.setFullName(m.getFullName()); u.setPhone(m.getPhone()); u.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("123456")); u.setRole("MEMBER"); u.setStatus("ACTIVE"); u.setGymId(m.getGymId()); users.save(u);
      }
      return ResponseEntity.ok(Map.of("message","✅ Member ameongezwa! Password yake ni 123456")); }catch(Exception e){ return ResponseEntity.status(500).body(Map.of("error",String.valueOf(e.getMessage()))); }
  }

  @GetMapping("/coaches") public ResponseEntity<?> coaches(){
    var list=new ArrayList<Map<String,Object>>();
    for(var u: users.findAll()){ if("COACH".equalsIgnoreCase(u.getRole())){ Map<String,Object> x=new HashMap<>(); x.put("id",u.getId()); x.put("full_name",u.getFullName()); x.put("phone",u.getPhone()); x.put("role",u.getRole()); x.put("status",u.getStatus()); list.add(x); } }
    return ResponseEntity.ok(list);
  }

  @PutMapping("/coach/{id}") public ResponseEntity<?> editCoach(@PathVariable Long id, @RequestBody Map<String,String> b){
    var opt=users.findById(id); if(opt.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Kocha hajapatikana"));
    User u=opt.get(); if(b.get("full_name")!=null) u.setFullName(b.get("full_name")); if(b.get("phone")!=null) u.setPhone(b.get("phone")); if(b.get("password")!=null && !b.get("password").trim().isEmpty()) u.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(b.get("password"))); if(b.get("status")!=null) u.setStatus(b.get("status")); users.save(u); return ResponseEntity.ok(Map.of("message","✅ Kocha amebadilishwa!"));
  }

  @DeleteMapping("/coach/{id}") public ResponseEntity<?> deleteCoach(@PathVariable Long id){ users.deleteById(id); return ResponseEntity.ok(Map.of("message","✅ Kocha amefutwa!")); }
}
