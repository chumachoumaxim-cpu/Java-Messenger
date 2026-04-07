package com.chumachou.messenger.controller;

import com.chumachou.common.dto.auth.AuthResponse;
import com.chumachou.common.dto.auth.LoginEmailRequest;
import com.chumachou.common.dto.auth.LoginRequest;
import com.chumachou.common.dto.auth.LogoutRequest;
import com.chumachou.common.dto.auth.RefreshTokenRequest;
import com.chumachou.common.dto.auth.RegisterRequest;
import com.chumachou.messenger.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/loginByEmail")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginEmailRequest request) {
        AuthResponse response = authService.loginByEmail(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/loginByLogin")
    public ResponseEntity<AuthResponse> loginByLogin(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.loginByLogin(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.ok().build();
    }
}
