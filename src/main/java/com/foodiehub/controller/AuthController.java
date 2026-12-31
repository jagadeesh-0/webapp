package com.foodiehub.controller;

import com.foodiehub.model.UserAccount;
import com.foodiehub.repository.UserAccountRepository;
import com.foodiehub.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwt;

    public AuthController(UserAccountRepository users, PasswordEncoder encoder,
                          AuthenticationManager authenticationManager, JwtUtil jwt) {
        this.users = users; this.encoder = encoder; this.authenticationManager = authenticationManager; this.jwt = jwt;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email.trim())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(error("An account with this email already exists."));
        }
        UserAccount user = new UserAccount();
        user.setName(request.name.trim());
        user.setEmail(request.email.trim().toLowerCase());
        user.setPhone(request.phone);
        user.setPasswordHash(encoder.encode(request.password));
        user.setRole("ROLE_CUSTOMER");
        users.save(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse(user));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email.trim().toLowerCase(), request.password));
        UserAccount user = users.findByEmailIgnoreCase(authentication.getName()).get();
        return ResponseEntity.ok(authResponse(user));
    }

    @GetMapping("/me")
    public Map<String, Object> me(java.security.Principal principal) {
        UserAccount user = users.findByEmailIgnoreCase(principal.getName()).get();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("id", user.getId()); result.put("name", user.getName());
        result.put("email", user.getEmail()); result.put("phone", user.getPhone()); result.put("role", user.getRole());
        return result;
    }

    private Map<String, Object> authResponse(UserAccount user) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("token", jwt.generate(user.getEmail(), user.getRole()));
        result.put("tokenType", "Bearer"); result.put("id", user.getId());
        result.put("name", user.getName()); result.put("email", user.getEmail()); result.put("role", user.getRole());
        return result;
    }
    private Map<String, String> error(String message) {
        Map<String, String> result = new LinkedHashMap<String, String>(); result.put("error", message); return result;
    }
    public static class RegisterRequest {
        @NotBlank @Size(max=100) public String name;
        @NotBlank @Email @Size(max=160) public String email;
        @NotBlank @Size(min=8, max=72) public String password;
        @Size(max=25) public String phone;
    }
    public static class LoginRequest {
        @NotBlank @Email public String email;
        @NotBlank public String password;
    }
}