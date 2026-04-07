package com.chumachou.messenger.config;

import com.chumachou.messenger.repository.UserRepository;
import com.chumachou.messenger.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

/**
 * STOMP channel interceptor для аутентификации WebSocket соединений.
 * <p>
 * Перехватывает STOMP CONNECT фреймы и извлекает JWT из заголовка {@code Authorization}.
 * При успешной валидации токена устанавливает {@link java.security.Principal} в сессию —
 * это позволяет Spring Security идентифицировать пользователя в рамках WS соединения.
 * <p>
 * Имеет наивысший приоритет ({@link Ordered#HIGHEST_PRECEDENCE}), чтобы
 * аутентификация выполнялась до любой другой обработки сообщений.
 */
@Configuration
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    /**
     * Обрабатывает входящие STOMP фреймы.
     * При команде CONNECT — валидирует JWT и устанавливает аутентификацию в сессию.
     * Остальные фреймы пропускаются без изменений.
     *
     * @param message входящее сообщение
     * @param channel канал
     * @return сообщение (возможно с установленным Principal)
     */
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = accessor.getFirstNativeHeader("Authorization");
            if (token != null && token.startsWith("Bearer ")) {
                token = token.substring(7);
                String login = jwtService.extractUsername(token);

                userRepository.findByLogin(login).ifPresent(user -> {
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                    accessor.setUser(auth);
                });
            }
        }
        return message;
    }
}
