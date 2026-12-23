package com.example.demo.controller;

import com.example.demo.security.JwtUtil;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final JwtUtil jwtUtil;

    public AuthController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Map<String, String> credentials){
        String username = credentials.get("username");
        String password = credentials.get("password");

        //simple error check so it don't crash
        if (username == null || username.isBlank() || !"password123".equals(password)){
            throw new IllegalArgumentException("Invalid Username and/or password. Try again!");
        }

        String token = jwtUtil.generateToken(username, "ROLE_CUSTOMER");
        return Map.of("token", token, "type", "Bearer");
    }
}