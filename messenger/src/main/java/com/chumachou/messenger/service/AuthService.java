package com.chumachou.messenger.service;

import com.chumachou.common.dto.auth.AuthResponse;
import com.chumachou.common.dto.auth.LoginEmailRequest;
import com.chumachou.common.dto.auth.LoginRequest;
import com.chumachou.common.dto.auth.LogoutRequest;
import com.chumachou.common.dto.auth.RefreshTokenRequest;
import com.chumachou.common.dto.auth.RegisterRequest;
import com.chumachou.messenger.model.entity.RefreshTokenEntity;
import com.chumachou.messenger.model.entity.UserEntity;
import com.chumachou.messenger.repository.RefreshTokenRepository;
import com.chumachou.messenger.repository.UserRepository;
import com.chumachou.messenger.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Сервис аутентификации и управления токенами.
 * <p>
 * Поддерживает вход по логину и по email. При каждом логине старый
 * refresh token пользователя инвалидируется и создаётся новый —
 * одновременно активна только одна сессия.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    /**
     * Регистрирует нового пользователя.
     * Проверяет уникальность логина и email перед сохранением.
     * {@code displayName} по умолчанию равен логину.
     *
     * @param request данные регистрации
     * @return пара access/refresh токенов
     * @throws IllegalArgumentException если логин или email уже заняты
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByLogin(request.getLogin())) {
            throw new IllegalArgumentException("Login is already taken");
        }
        if (userRepository.existsByUserEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered");
        }

        UserEntity user = new UserEntity();
        user.setLogin(request.getLogin());
        user.setUserEmail(request.getEmail());
        user.setDisplayName(request.getLogin());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        userRepository.save(user);

        return generateTokens(user, "User registered successfully");
    }

    /**
     * Аутентификация по email и паролю.
     *
     * @param request email + пароль
     * @return пара access/refresh токенов
     * @throws IllegalArgumentException если пользователь не найден или пароль неверный
     */
    @Transactional
    public AuthResponse loginByEmail(LoginEmailRequest request) {
        UserEntity user = userRepository.findByUserEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getLogin(), request.getPassword())
        );

        return generateTokens(user, "Login successful");
    }

    /**
     * Аутентификация по логину и паролю.
     *
     * @param request логин + пароль
     * @return пара access/refresh токенов
     * @throws IllegalArgumentException если пользователь не найден или пароль неверный
     */
    @Transactional
    public AuthResponse loginByLogin(LoginRequest request) {
        UserEntity user = userRepository.findByLogin(request.getLogin())
                .orElseThrow(() -> new IllegalArgumentException("Invalid login or password"));

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getLogin(), request.getPassword())
        );

        return generateTokens(user, "Login successful");
    }

    /**
     * Выдаёт новый access token по действующему refresh token.
     * Refresh token при этом не меняется.
     *
     * @param request refresh token
     * @return новый access token + тот же refresh token
     * @throws IllegalArgumentException если токен не найден, отозван или истёк
     */
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        RefreshTokenEntity token = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (token.isRevoked()) {
            throw new IllegalArgumentException("Refresh token has been revoked");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Refresh token expired");
        }

        String accessToken = jwtService.generateAccessToken(token.getUser());
        return AuthResponse.builder()
                .message("Refresh token successful")
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    /**
     * Инвалидирует refresh token — завершает сессию пользователя.
     *
     * @param request refresh token для отзыва
     * @throws IllegalArgumentException если токен не найден
     */
    public void logout(LogoutRequest request) {
        RefreshTokenEntity token = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        refreshTokenRepository.delete(token);
    }

    /**
     * Генерирует пару токенов для пользователя.
     * Удаляет все предыдущие refresh tokens пользователя перед созданием нового.
     *
     * @param user    пользователь
     * @param message сообщение в ответе
     * @return {@link AuthResponse} с токенами
     */
    private AuthResponse generateTokens(UserEntity user, String message) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = jwtService.generateRefreshToken(user);

        // Одна активная сессия на пользователя
        refreshTokenRepository.deleteByUser(user);

        RefreshTokenEntity refreshToken = new RefreshTokenEntity();
        refreshToken.setToken(rawRefreshToken);
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(jwtService.getRefreshTokenExpiry());
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .message(message)
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .build();
    }
}
