package com.gym.controller;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestControllerAdvice
public class GlobalErrorHandler {
  @ExceptionHandler(Exception.class)
  public ResponseEntity<?> handle(Exception e){
    e.printStackTrace();
    Map<String,Object> err = new HashMap<>();
    err.put("error", "Internal Server Error: " + e.getMessage());
    err.put("cause", e.getClass().getSimpleName());
    for(var st : e.getStackTrace()){
      if(st.getClassName().startsWith("com.gym")){
        err.put("at", st.getClassName() + "." + st.getMethodName() + " line " + st.getLineNumber());
        break;
      }
    }
    return ResponseEntity.status(500).body(err);
  }
}
