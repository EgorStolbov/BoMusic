package com.manul.bomusic.controller;

import com.manul.bomusic.dto.AdminResponse;
import com.manul.bomusic.entity.Admin;
import com.manul.bomusic.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AdminResponse>> getAllAdmins() {
        List<Admin> admins = adminService.getAllAdmins();
        return ResponseEntity.ok(admins.stream().map(this::mapToResponse).toList());
    }

    @PostMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminResponse> addAdmin(@PathVariable Long userId) {
        Admin admin = adminService.addAdmin(userId);
        return ResponseEntity.ok(mapToResponse(admin));
    }

    @DeleteMapping("/{adminId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> removeAdmin(@PathVariable Long adminId) {
        adminService.removeAdmin(adminId);
        return ResponseEntity.ok(Map.of("message", "Admin rights removed"));
    }

    @GetMapping("/check/{userId}")
    public ResponseEntity<Map<String, Boolean>> checkIsAdmin(@PathVariable Long userId) {
        boolean isAdmin = adminService.isAdmin(userId);
        return ResponseEntity.ok(Map.of("isAdmin", isAdmin));
    }

    private AdminResponse mapToResponse(Admin admin) {
        return AdminResponse.builder()
                .id(admin.getId())
                .userId(admin.getUser().getId())
                .username(admin.getUser().getUsername())
                .email(admin.getUser().getEmail())
                .active(admin.getActive())
                .createdAt(admin.getCreatedAt())
                .updatedAt(admin.getUpdatedAt())
                .build();
    }
}
