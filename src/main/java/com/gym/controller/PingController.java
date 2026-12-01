package com.gym.controller;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
public class PingController {

  @GetMapping("/api/auth/ping")
  public Map<String,String> ping(){
    return Map.of("status","OK","message","Backend Ipo!");
  }

  @GetMapping("/api/ping")
  public Map<String,String> ping2(){
    return Map.of("status","OK","message","Backend Ipo!");
  }

  @GetMapping("/ping")
  public Map<String,String> ping3(){
    return Map.of("status","OK","message","Backend Ipo!");
  }
}
