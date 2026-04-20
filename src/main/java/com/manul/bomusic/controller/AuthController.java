package com.manul.bomusic.controller;

import com.manul.bomusic.dto.JwtResponse;
import com.manul.bomusic.dto.LoginRequest;
import com.manul.bomusic.dto.RefreshTokenResponse;
import com.manul.bomusic.dto.RegisterRequest;
import com.manul.bomusic.entity.Admin;
import com.manul.bomusic.entity.RefreshToken;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.AdminRepository;
import com.manul.bomusic.repository.UserRepository;
import com.manul.bomusic.security.JwtTokenProvider;
import com.manul.bomusic.service.AuthService;
import com.manul.bomusic.service.RefreshTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final RefreshTokenService refreshTokenService;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.getUsername(), request.getEmail(), request.getPassword());
        return ResponseEntity.ok(new JwtResponse("Registration successful", user.getId(), user.getUsername()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        String token = authService.login(request.getUsername(), request.getPassword());

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId());

        return ResponseEntity.ok(Map.of(
                "accessToken", token,
                "refreshToken", refreshToken.getToken(),
                "userId", user.getId(),
                "username", user.getUsername()
        ));
    }

    @PostMapping("/refresh")
    @Transactional
    public ResponseEntity<?> refresh(@RequestBody Map<String, String> request) {
        String refreshTokenStr = request.get("refreshToken");
        if (refreshTokenStr == null || refreshTokenStr.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Refresh token is required"));
        }

        try {
            RefreshToken token = refreshTokenService.findByToken(refreshTokenStr)
                    .orElseThrow(() -> new RuntimeException("Refresh token not found"));

            refreshTokenService.verifyExpiration(token);

            // Eagerly fetch user data within transaction
            User user = token.getUser();
            Long userId = user.getId();
            String username = user.getUsername();
            boolean isAdmin = adminRepository.findByUserId(userId)
                    .map(Admin::getActive)
                    .orElse(false);

            var authorities = isAdmin
                    ? java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))
                    : java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"));
            Authentication auth = new UsernamePasswordAuthenticationToken(username, null, authorities);

            String newAccessToken = jwtTokenProvider.generateToken(auth);
            RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(userId);

            return ResponseEntity.ok(Map.of(
                    "accessToken", newAccessToken,
                    "refreshToken", newRefreshToken.getToken(),
                    "userId", userId,
                    "username", username
            ));
        } catch (RuntimeException e) {
            log.warn("Token refresh failed: {}", e.getMessage());
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error during token refresh", e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error"));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(Authentication authentication) {
        if (authentication != null) {
            User user = userRepository.findByUsername(authentication.getName())
                    .orElse(null);
            if (user != null) {
                refreshTokenService.revokeByUserId(user.getId());
            }
        }
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }
}
