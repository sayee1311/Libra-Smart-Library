package com.example.demo.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Admin;
import com.example.demo.repository.AdminRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminRepository adminRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    // ADMIN LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> loginData,
            HttpServletRequest request) {

        String username = loginData.get("username");
        String password = loginData.get("password");

        if (username == null || password == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Username and password are required!"));
        }

        Admin admin = adminRepository.findByUsername(username)
                .orElse(null);

        if (admin == null ||
                !passwordEncoder.matches(password, admin.getPasswordHash())) {

            return ResponseEntity.status(401)
                    .body(Map.of("message",
                            "Invalid username or password!"));
        }

        HttpSession session = request.getSession(true);
        request.changeSessionId();

        session.setAttribute("adminId", admin.getAdminId());
        session.setAttribute("adminUsername", admin.getUsername());

        return ResponseEntity.ok(
                Map.of(
                        "message", "Admin login successful!",
                        "username", admin.getUsername()
                )
        );
    }

    // CHECK ADMIN SESSION
    @GetMapping("/session")
    public ResponseEntity<?> checkSession(HttpSession session) {

        Integer adminId = (Integer) session.getAttribute("adminId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Admin login required!"));
        }

        return ResponseEntity.ok(
                Map.of(
                        "message", "Admin authenticated!",
                        "username", session.getAttribute("adminUsername")
                )
        );
    }

    // ADMIN LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {

        session.invalidate();

        return ResponseEntity.ok(
                Map.of("message", "Admin logged out successfully!")
        );
    }
}