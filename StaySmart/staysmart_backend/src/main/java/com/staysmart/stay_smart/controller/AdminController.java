package com.staysmart.stay_smart.controller;

import com.staysmart.stay_smart.dto.AdminLoginRequest;
import com.staysmart.stay_smart.dto.AdminLoginResponse;
import com.staysmart.stay_smart.security.AuthSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final AuthSessionService authSessionService;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPasswordHash;

    public AdminController(
            AuthSessionService authSessionService,
            PasswordEncoder passwordEncoder,
            @Value("${staysmart.admin.username:}") String adminUsername,
            @Value("${staysmart.admin.password-hash:}") String adminPasswordHash
    ) {
        this.authSessionService = authSessionService;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPasswordHash = adminPasswordHash;
    }

    @PostMapping("/login")
    public ResponseEntity<AdminLoginResponse> login(@RequestBody AdminLoginRequest request) {
        if (request == null || request.getUsername() == null || request.getPassword() == null) {
            return ResponseEntity.badRequest().body(new AdminLoginResponse(false, "Username and password are required", null, null));
        }

        if (adminUsername == null || adminUsername.isBlank() || adminPasswordHash == null || adminPasswordHash.isBlank()) {
            log.error("Admin login attempted but admin credentials are not configured.");
            return ResponseEntity.status(503).body(new AdminLoginResponse(false, "Admin login is not configured.", null, null));
        }

        if (adminUsername.equals(request.getUsername()) && passwordEncoder.matches(request.getPassword(), adminPasswordHash)) {
            String authToken = authSessionService.createAdminSession(request.getUsername());
            log.debug("Admin login successful for username: {}", request.getUsername());
            return ResponseEntity.ok(new AdminLoginResponse(true, "Login successful", "/admin/dashboard", authToken));
        }

        return ResponseEntity.status(401).body(new AdminLoginResponse(false, "Invalid credentials", null, null));
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Admin API is running");
    }
}
