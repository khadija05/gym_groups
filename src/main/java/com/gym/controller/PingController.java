package com.gym.controller;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class PingController {
  @GetMapping("/ping")
  public Map<String,String> ping(){
    return Map.of("status","OK","message","PingController Ipo!");
  }
}
