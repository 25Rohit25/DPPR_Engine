package com.dppr.common.controller;

import com.dppr.common.enums.Role;
import com.dppr.common.security.JwtTokenProvider;
import com.dppr.common.security.UserDetailsServiceImpl;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtTokenProvider tokenProvider;
    private final UserDetailsServiceImpl userDetailsService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        // In-memory Authentication
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());

        String password = userDetails.getPassword().replace("{noop}", "");
        if (!password.equals(request.getPassword())) {
            throw new BadCredentialsException("Invalid password");
        }

        UUID userId = userDetailsService.getUserId(request.getUsername());
        Role role = userDetailsService.getUserRole(request.getUsername());

        String token = tokenProvider.generateToken(userId, role);

        return ResponseEntity.ok(new AuthResponse(token));
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody RegisterRequest request) {
        Role role = request.getRole() != null ? request.getRole() : Role.USER;
        userDetailsService.register(request.getUsername(), request.getPassword(), role);
        return ResponseEntity.ok("User registered successfully");
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    @Data
    public static class RegisterRequest {
        private String username;
        private String password;
        private Role role;
    }

    @Data
    public static class AuthResponse {
        private final String token;
    }
}
