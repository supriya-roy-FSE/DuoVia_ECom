package com.staysmart.stay_smart.controller;

import com.staysmart.stay_smart.dto.UserLoginRequest;
import com.staysmart.stay_smart.dto.UserLoginResponse;
import com.staysmart.stay_smart.dto.UserProfileResponse;
import com.staysmart.stay_smart.dto.UserRequest;
import com.staysmart.stay_smart.entity.UserEntity;
import com.staysmart.stay_smart.security.AuthSession;
import com.staysmart.stay_smart.security.AuthSessionService;
import com.staysmart.stay_smart.storage.DataStore;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final DataStore dataStore;
    private final PasswordEncoder passwordEncoder;
    private final AuthSessionService authSessionService;

    public UserController(DataStore dataStore, PasswordEncoder passwordEncoder, AuthSessionService authSessionService) {
        this.dataStore = dataStore;
        this.passwordEncoder = passwordEncoder;
        this.authSessionService = authSessionService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserLoginResponse> register(@RequestBody UserRequest request) {
        if (request == null || request.getUserId() == null || request.getUserId().isBlank()) {
            return ResponseEntity.badRequest().body(new UserLoginResponse(false, "User ID is required.", null, null));
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(new UserLoginResponse(false, "Password is required.", null, null));
        }

        if (request.getUserName() == null || request.getUserName().isBlank()) {
            return ResponseEntity.badRequest().body(new UserLoginResponse(false, "User name is required.", null, null));
        }

        if (request.getUserEmail() == null || request.getUserEmail().isBlank()) {
            return ResponseEntity.badRequest().body(new UserLoginResponse(false, "Email is required.", null, null));
        }

        if (dataStore.findUserByUserId(request.getUserId()) != null) {
            return ResponseEntity.status(409).body(new UserLoginResponse(false, "This user ID is already registered.", null, null));
        }

        if (dataStore.findUserByEmail(request.getUserEmail()) != null) {
            return ResponseEntity.status(409).body(new UserLoginResponse(false, "This email is already in use.", null, null));
        }

        UserEntity user = new UserEntity(
                request.getUserName(),
                request.getUserEmail(),
                request.getPhone(),
                request.getAddress(),
                request.getUserId(),
            passwordEncoder.encode(request.getPassword())
        );
        if (user.getId() == null) {
            user.setId(System.currentTimeMillis());
        }
        if (user.getCreateDate() == null || user.getCreateDate().isBlank()) {
            user.setCreateDate(java.time.LocalDateTime.now().toString());
        }

        UserEntity saved = dataStore.saveUser(user);
        String authToken = authSessionService.createUserSession(saved);
        return ResponseEntity.ok(new UserLoginResponse(true, "Registration successful.", UserProfileResponse.from(saved), authToken));
    }

    @PostMapping("/login")
    public ResponseEntity<UserLoginResponse> login(@RequestBody UserLoginRequest request) {
        if (request == null || request.getUserId() == null || request.getUserId().isBlank()) {
            return ResponseEntity.badRequest().body(new UserLoginResponse(false, "User ID is required.", null, null));
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(new UserLoginResponse(false, "Password is required.", null, null));
        }

        UserEntity user = dataStore.findUserByUserId(request.getUserId());
        if (user == null) {
            return ResponseEntity.status(401).body(new UserLoginResponse(false, "this credential combinationdoesnot exists", null, null));
        }

        String storedPassword = user.getPassword();
        if (storedPassword == null || storedPassword.isBlank()) {
            return ResponseEntity.status(401).body(new UserLoginResponse(false, "this credential combinationdoesnot exists", null, null));
        }

        boolean authenticated = passwordEncoder.matches(request.getPassword(), storedPassword);
        if (!authenticated && isLegacyPlaintextPassword(storedPassword) && request.getPassword().equals(storedPassword)) {
            authenticated = true;
            String migratedHash = passwordEncoder.encode(request.getPassword());
            user.setPassword(migratedHash);
            dataStore.updateUserPassword(user.getUserId(), migratedHash);
        }

        if (!authenticated) {
            return ResponseEntity.status(401).body(new UserLoginResponse(false, "this credential combinationdoesnot exists", null, null));
        }

        String authToken = authSessionService.createUserSession(user);
        return ResponseEntity.ok(new UserLoginResponse(true, "Login successful.", UserProfileResponse.from(user), authToken));
    }

    @GetMapping("/me/{userSkSeq}")
    public ResponseEntity<UserProfileResponse> getProfile(Authentication authentication, @PathVariable Long userSkSeq) {
        if (!canAccessUser(authentication, userSkSeq)) {
            return ResponseEntity.status(403).build();
        }

        UserEntity user = dataStore.findUserByUserSkSeq(userSkSeq);
        return user == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(UserProfileResponse.from(user));
    }

    private boolean isLegacyPlaintextPassword(String value) {
        return !(value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$"));
    }

    private boolean canAccessUser(Authentication authentication, Long userSkSeq) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        if (authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals)) {
            return true;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof AuthSession authSession)) {
            return false;
        }

        return Objects.equals(authSession.userSkSeq(), userSkSeq);
    }
}
