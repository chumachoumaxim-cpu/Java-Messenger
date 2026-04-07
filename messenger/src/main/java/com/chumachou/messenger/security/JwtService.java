package com.chumachou.messenger.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.function.Function;

/**
 * Сервис для генерации и валидации JWT токенов.
 * <p>
 * Использует алгоритм HMAC-SHA с секретным ключом из конфигурации.
 * Поддерживает два типа токенов:
 * <ul>
 *   <li>Access token — короткоживущий (по умолчанию 15 минут), используется в каждом запросе</li>
 *   <li>Refresh token — долгоживущий (по умолчанию 7 дней), используется для получения нового access token</li>
 * </ul>
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpiration;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    /**
     * Генерирует access token для пользователя.
     *
     * @param userDetails данные пользователя
     * @return подписанный JWT access token
     */
    public String generateAccessToken(UserDetails userDetails) {
        return buildToken(userDetails, accessTokenExpiration);
    }

    /**
     * Генерирует refresh token для пользователя.
     *
     * @param userDetails данные пользователя
     * @return подписанный JWT refresh token
     */
    public String generateRefreshToken(UserDetails userDetails) {
        return buildToken(userDetails, refreshTokenExpiration);
    }

    /**
     * Извлекает логин пользователя из токена (поле {@code sub}).
     *
     * @param token JWT токен
     * @return логин пользователя
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Вычисляет дату истечения refresh token от текущего момента.
     *
     * @return дата и время истечения
     */
    public LocalDateTime getRefreshTokenExpiry() {
        return LocalDateTime.now().plusSeconds(refreshTokenExpiration / 1000);
    }

    /**
     * Проверяет валидность токена: совпадение логина и отсутствие истечения срока.
     *
     * @param token       JWT токен
     * @param userDetails данные пользователя для сравнения
     * @return {@code true} если токен валиден
     */
    public boolean validateToken(String token, UserDetails userDetails) {
        String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    /**
     * Строит JWT токен с указанным временем жизни.
     *
     * @param userDetails данные пользователя (логин в {@code sub})
     * @param expiration  время жизни в миллисекундах
     * @return подписанный JWT
     */
    private String buildToken(UserDetails userDetails, long expiration) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * @param token JWT токен
     * @return {@code true} если срок действия токена истёк
     */
    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    /**
     * Извлекает произвольный claim из токена.
     *
     * @param token          JWT токен
     * @param claimsResolver функция для извлечения нужного поля
     * @param <T>            тип возвращаемого значения
     * @return значение claim
     */
    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claimsResolver.apply(claims);
    }

    /**
     * Создаёт HMAC-SHA ключ из секрета в конфигурации.
     *
     * @return секретный ключ для подписи токенов
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
