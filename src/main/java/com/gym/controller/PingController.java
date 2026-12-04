package com.gym.controller;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api") // <-- Badilisha kutoka /api/auth kwenda /api
public class PingController {
  @GetMapping("/ping") // Sasa itakuwa /api/ping, sio /api/auth/ping
  public Map<String,String> ping(){
    return Map.of("status","OK","message","Backend Ipo!");
  }
}
