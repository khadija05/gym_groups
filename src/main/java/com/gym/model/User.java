package com.gym.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="users")
public class User {

  @Id
  @GeneratedValue(strategy=GenerationType.IDENTITY)
  private Long id;

  @Column(name="full_name")
  private String fullName;

  private String phone;

  private String password;

  private String role = "MEMBER";

  @Column(name="gym_id")
  private Long gymId;

  private String status = "ACTIVE";

  @Column(name="subscription_status")
  private String subscriptionStatus = "ACTIVE";

  @Column(name="subscription_expires_at")
  private LocalDateTime subscriptionExpiresAt;

  // ✅ REKEBISHO KUU: DB ina is_active, sio active
  @Column(name="is_active")
  private boolean active = true;

  // --- Getters & Setters ---
  public Long getId(){ return id; }
  public void setId(Long id){ this.id = id; }

  public String getFullName(){ return fullName; }
  public void setFullName(String n){ this.fullName = n; }

  public String getPhone(){ return phone; }
  public void setPhone(String p){ this.phone = p; }

  public String getPassword(){ return password; }
  public void setPassword(String p){ this.password = p; }

  // Kwa ajili ya code za zamani zilizokuwa zinatumia getPasswordHash
  public String getPasswordHash(){ return password; }
  public void setPasswordHash(String p){ this.password = p; }

  public String getRole(){ return role; }
  public void setRole(String r){ this.role = r; }

  public Long getGymId(){ return gymId; }
  public void setGymId(Long g){ this.gymId = g; }

  public String getStatus(){ return status; }
  public void setStatus(String s){ this.status = s; }

  public String getSubscriptionStatus(){ return subscriptionStatus; }
  public void setSubscriptionStatus(String s){ this.subscriptionStatus = s; }

  public LocalDateTime getSubscriptionExpiresAt(){ return subscriptionExpiresAt; }
  public void setSubscriptionExpiresAt(LocalDateTime d){ this.subscriptionExpiresAt = d; }

  public boolean isActive(){ return active; }
  public boolean getActive(){ return active; }
  public void setActive(boolean a){ this.active = a; }
}
