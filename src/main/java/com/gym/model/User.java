package com.gym.model;
import jakarta.persistence.*;

@Entity
@Table(name="users")
public class User {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
  private Long id;
  private String fullName;
  @Column(unique=true)
  private String phone;
  private String password;
  private String role = "MEMBER";
  private String status = "ACTIVE";
  private Long gymId = 0L;

  public Long getId(){ return id; }
  public void setId(Long id){ this.id = id; }
  public String getFullName(){ return fullName; }
  public void setFullName(String v){ this.fullName = v; }
  public String getPhone(){ return phone; }
  public void setPhone(String v){ this.phone = v; }
  public String getPassword(){ return password; }
  // ✅ ZOTE MBILI ZINAHITAJIKA - AuthController inatumia setPassword, Dashboard inatumia setPasswordHash
  public void setPassword(String p){ this.password = p; }
  public void setPasswordHash(String p){ this.password = p; }
  public String getPasswordHash(){ return password; }
  public String getRole(){ return role; }
  public void setRole(String v){ this.role = v; }
  public String getStatus(){ return status; }
  public void setStatus(String v){ this.status = v; }
  public Long getGymId(){ return gymId; }
  public void setGymId(Long v){ this.gymId = v; }
}
