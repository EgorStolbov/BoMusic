package com.manul.bomusic.service;

import com.manul.bomusic.entity.Admin;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.AdminRepository;
import com.manul.bomusic.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminRepository adminRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public boolean isAdmin(Long userId) {
        return adminRepository.findByUserId(userId)
                .map(Admin::getActive)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public List<Admin> getAllAdmins() {
        return adminRepository.findAllActiveWithUsers();
    }

    @Transactional
    public Admin addAdmin(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (adminRepository.findByUserId(userId).isPresent()) {
            throw new RuntimeException("User is already an admin");
        }

        Admin admin = Admin.builder()
                .user(user)
                .active(true)
                .build();

        return adminRepository.save(admin);
    }

    @Transactional
    public void removeAdmin(Long adminId) {
        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Admin record not found"));

        admin.setActive(false);
        adminRepository.save(admin);
    }

    @Transactional
    public void deleteAdminRecord(Long adminId) {
        if (!adminRepository.existsById(adminId)) {
            throw new RuntimeException("Admin record not found");
        }
        adminRepository.deleteById(adminId);
    }
}
