package com.gym.controller;
import com.gym.model.*; import com.gym.repository.*;
import org.springframework.http.ResponseEntity; import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.*;

@RestController @RequestMapping("/api")
public class DashboardController {
  private final UserRepo users; private final GymRepo gyms; private final MemberRepo members; private final PaymentRepo payments; private final AttendanceRepo attendance; private final WorkoutRepo workouts;
  public DashboardController(UserRepo u,GymRepo g,MemberRepo m,PaymentRepo p,AttendanceRepo a,WorkoutRepo w){ this.users=u; this.gyms=g; this.members=m; this.payments=p; this.attendance=a; this.workouts=w; }

  // ✅ Helper: Tafuta Gym ya aliye-login kwa simu yake
  private Long gymOf(String phone){
    var u = users.findByPhone(phone);
    if(u.isPresent() && u.get().getGymId()!=null) return u.get().getGymId();
    var m = members.findByPhone(phone);
    if(m.isPresent()) return m.get().getGymId();
    return null;
  }

  @GetMapping("/dashboard") public ResponseEntity<?> dash(@RequestHeader(value="Authorization", required=false) String auth, @RequestParam(value="phone", required=false) String phone){
    Map<String,Object> d=new HashMap<>();
    Long myGym = phone!=null ? gymOf(phone) : null;
    // OWNER anaona zote, COACH/MEMBER wanaona za Gym yao tu
    var allMembers = members.findAll();
    if(myGym!=null) allMembers = allMembers.stream().filter(m->myGym.equals(m.getGymId())).toList();

    d.put("gyms", gyms.count()); d.put("members", allMembers.size());
    long income = payments.findAll().stream().filter(p-> myGym==null || myGym.equals(p.getGymId())).mapToLong(p->p.getAmount()==null?0:p.getAmount()).sum();
    d.put("income", income); d.put("today", attendance.countByDate(LocalDate.now()));
    var list=new ArrayList<Map<String,Object>>();
    for(var m: allMembers){
      Map<String,Object> x=new HashMap<>(); x.put("id",m.getId()); x.put("full_name",m.getFullName()); x.put("phone",m.getPhone()); x.put("email",m.getEmail()); x.put("gender",m.getGender()); x.put("age",m.getAge()); x.put("weightStart",m.getWeightStart()); x.put("weightNow",m.getWeightNow()); x.put("weightGoal",m.getWeightGoal()); x.put("height",m.getHeight()); x.put("goal",m.getGoal()); x.put("address",m.getAddress()); x.put("emergencyPhone",m.getEmergencyPhone()); x.put("plan",m.getPlan()); x.put("status",m.getDisplayStatus()); x.put("end_date",String.valueOf(m.getEndDate())); x.put("gymId",m.getGymId());
      long paid = payments.findAll().stream().filter(p->p.getMemberId()!=null && p.getMemberId().equals(m.getId())).mapToLong(p->p.getAmount()==null?0:p.getAmount()).sum();
      int expected = "Miezi 3".equals(m.getPlan()) ? 130000 : "Mwaka 1".equals(m.getPlan()) ? 400000 : 50000;
      x.put("paid", paid); x.put("expected", expected); x.put("deni", Math.max(0, expected-paid));
      list.add(x);
    }
    d.put("list", list); d.put("workout","Pushups 3x10, Squats 3x12, Plank 1 min");
    return ResponseEntity.ok(d);
  }

  @GetMapping("/my-payments") public ResponseEntity<?> myPayments(){
    var list=new ArrayList<Map<String,Object>>();
    for(var p: payments.findAll()){ Map<String,Object> x=new HashMap<>(); x.put("id",p.getId()); x.put("member_id",p.getMemberId()); x.put("amount",p.getAmount()); x.put("plan",p.getPlan()); x.put("phone",p.getPhone()); x.put("status",p.getStatus()); list.add(x); }
    return ResponseEntity.ok(list);
  }

  @GetMapping("/my-workouts") public ResponseEntity<?> myWorkouts(){
    var list=new ArrayList<Map<String,Object>>();
    for(var w: workouts.findAll()){ Map<String,Object> x=new HashMap<>(); x.put("id",w.getId()); x.put("member_id",w.getMemberId()); x.put("plan_text",w.getPlanText()); list.add(x); }
    return ResponseEntity.ok(list);
  }

  @PostMapping("/pay") public ResponseEntity<?> pay(@RequestBody Map<String,Object> b){
    try{ Long mid=Long.valueOf(String.valueOf(b.get("member_id"))); Integer amt=Integer.valueOf(String.valueOf(b.get("amount")));
      var mOpt=members.findById(mid); if(mOpt.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Member hajapatikana"));
      var m=mOpt.get(); Payment p=new Payment(); p.setMemberId(mid); p.setGymId(m.getGymId()); p.setAmount(amt); p.setPlan(m.getPlan()); p.setPhone(m.getPhone()); p.setGymName("Gym"); p.setStatus("PAID"); payments.save(p);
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
    String phone=b.getOrDefault("phone","").trim();
    if(users.existsByPhone(phone)) return ResponseEntity.badRequest().body(Map.of("error","⚠️ Namba "+phone+" ishasajiliwa!"));
    User u=new User(); u.setFullName(b.getOrDefault("full_name","Kocha")); u.setPhone(phone); u.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(b.getOrDefault("password","123456"))); u.setRole("COACH"); u.setStatus("ACTIVE");
    try{ u.setGymId(Long.valueOf(b.getOrDefault("gymId","0"))); }catch(Exception ignored){ u.setGymId(0L); }
    users.save(u); return ResponseEntity.ok(Map.of("message","✅ Kocha ameongezwa!"));
  }

  // ✅ MEMBER - TAARIFA ZOTE
  @PostMapping("/member") public ResponseEntity<?> addMember(@RequestBody Map<String,Object> b){
    try{
      String phone=String.valueOf(b.getOrDefault("phone","")).trim();
      if(phone.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Jaza Simu"));
      if(members.existsByPhone(phone) || users.existsByPhone(phone)) return ResponseEntity.badRequest().body(Map.of("error","⚠️ Namba "+phone+" ishasajiliwa! Tumia namba nyingine."));
      Member m=new Member();
      m.setFullName(String.valueOf(b.getOrDefault("full_name","")));
      m.setPhone(phone);
      m.setEmail(String.valueOf(b.getOrDefault("email","")));
      m.setGender(String.valueOf(b.getOrDefault("gender","Mwanaume")));
      try{ m.setAge(Integer.valueOf(String.valueOf(b.getOrDefault("age","20")))); }catch(Exception ignored){ m.setAge(20); }
      try{ m.setWeightStart(Double.valueOf(String.valueOf(b.getOrDefault("weightStart","0")))); m.setWeightNow(Double.valueOf(String.valueOf(b.getOrDefault("weightStart","0")))); }catch(Exception ignored){}
      try{ m.setWeightGoal(Double.valueOf(String.valueOf(b.getOrDefault("weightGoal","0")))); }catch(Exception ignored){}
      try{ m.setHeight(Double.valueOf(String.valueOf(b.getOrDefault("height","0")))); }catch(Exception ignored){}
      m.setGoal(String.valueOf(b.getOrDefault("goal","Kupunguza Uzito")));
      m.setAddress(String.valueOf(b.getOrDefault("address","")));
      m.setEmergencyPhone(String.valueOf(b.getOrDefault("emergencyPhone","")));
      m.setPlan(String.valueOf(b.getOrDefault("plan","Mwezi 1")));
      m.setStatus("ACTIVE");
      try{ m.setGymId(Long.valueOf(String.valueOf(b.getOrDefault("gymId","0")))); }catch(Exception ignored){ m.setGymId(0L); }
      m.setEndDate(LocalDate.now().plusDays(30)); members.save(m);
      User u=new User(); u.setFullName(m.getFullName()); u.setPhone(phone); u.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("123456")); u.setRole("MEMBER"); u.setStatus("ACTIVE"); u.setGymId(m.getGymId()); users.save(u);
      return ResponseEntity.ok(Map.of("message","✅ Member ameongezwa! Password yake ni 123456"));
    }catch(Exception e){ return ResponseEntity.status(500).body(Map.of("error",String.valueOf(e.getMessage()))); }
  }

  @GetMapping("/coaches") public ResponseEntity<?> coaches(@RequestParam(value="phone", required=false) String phone){
    Long myGym = phone!=null ? gymOf(phone) : null;
    var list=new ArrayList<Map<String,Object>>();
    for(var u: users.findAll()){ if("COACH".equalsIgnoreCase(u.getRole()) && (myGym==null || myGym.equals(u.getGymId()))){ Map<String,Object> x=new HashMap<>(); x.put("id",u.getId()); x.put("full_name",u.getFullName()); x.put("phone",u.getPhone()); x.put("role",u.getRole()); x.put("status",u.getStatus()); list.add(x); } }
    return ResponseEntity.ok(list);
  }

  @PutMapping("/coach/{id}") public ResponseEntity<?> editCoach(@PathVariable Long id, @RequestBody Map<String,String> b){
    var opt=users.findById(id); if(opt.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error","Kocha hajapatikana"));
    User u=opt.get(); if(b.get("full_name")!=null) u.setFullName(b.get("full_name")); if(b.get("phone")!=null) u.setPhone(b.get("phone")); if(b.get("password")!=null && !b.get("password").trim().isEmpty()) u.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(b.get("password"))); if(b.get("status")!=null) u.setStatus(b.get("status")); users.save(u); return ResponseEntity.ok(Map.of("message","✅ Kocha amebadilishwa!"));
  }

  @DeleteMapping("/coach/{id}") public ResponseEntity<?> deleteCoach(@PathVariable Long id){ users.deleteById(id); return ResponseEntity.ok(Map.of("message","✅ Kocha amefutwa!")); }
}
