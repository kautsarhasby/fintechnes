package com.fintechnes.payment_engine.controller;

import java.util.Map;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fintechnes.payment_engine.entity.Role;
import com.fintechnes.payment_engine.entity.User;
import com.fintechnes.payment_engine.repository.UserRepository;
import com.fintechnes.payment_engine.security.JwtService;
import com.fintechnes.payment_engine.util.MaskingUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController 
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> request) {
        String identityNumber = request.get("identityNumber");
        String roleStr = request.getOrDefault("role", "CUSTOMER").toUpperCase();

        if (!Set.of("ADMIN_FINANCE", "CUSTOMER").contains(roleStr)) {
            throw new RuntimeException("Invalid Role");
        }
        
        Role userRole = Role.valueOf(roleStr);
        log.info("New user : {} with identity number : {}", request.get("username"),
                MaskingUtil.maskIdentityNumber(identityNumber));

        User user = User.builder()
                .username(request.get("username"))
                .passwordHash(passwordEncoder.encode(request.get("password")))
                .identityNumber(identityNumber)
                .role(userRole)
                .build();

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "User created successfully"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        User user = userRepository.findByUsername(request.get("username"))
                .orElseThrow(() -> new RuntimeException("Invalid username or password"));

        if (!passwordEncoder.matches(request.get("password"), user.getPasswordHash())) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid Username or Password"));
        }

        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        log.info("Login for user: {} with Identity Number: {} Successfully", user.getUsername(),
                MaskingUtil.maskIdentityNumber(user.getIdentityNumber()));

        return ResponseEntity.ok(Map.of("token", token, "role", user.getRole()));
    }

}
