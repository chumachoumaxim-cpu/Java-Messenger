package com.chumachou.messenger.controller;

import com.chumachou.common.dto.user.DeleteUserRequest;
import com.chumachou.common.dto.user.UserResponse;
import com.chumachou.messenger.model.entity.UserEntity;
import com.chumachou.messenger.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMe(@AuthenticationPrincipal UserEntity currentUser) {
        return ResponseEntity.ok(userService.getCurrentUser(currentUser));
    }

    @GetMapping("/{login}")
    public ResponseEntity<UserResponse> getByLogin(@PathVariable String login) {
        return ResponseEntity.ok(userService.getUserByLogin(login));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMe(
            @Valid @RequestBody DeleteUserRequest request,
            @AuthenticationPrincipal UserEntity currentUser) {
        userService.deleteAccount(currentUser, request.getPassword());
        return ResponseEntity.noContent().build();
    }
}
