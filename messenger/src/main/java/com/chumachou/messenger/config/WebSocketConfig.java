package com.chumachou.messenger.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.MessageConverter;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

/**
 * Конфигурация WebSocket и STOMP message broker.
 * <p>
 * Топики:
 * <ul>
 *   <li>{@code /topic/chat.{chatId}} — broadcast новых сообщений всем участникам чата</li>
 *   <li>{@code /queue} — зарезервировано для персональных уведомлений</li>
 * </ul>
 * <p>
 * Кастомный {@link MappingJackson2MessageConverter} с {@link JavaTimeModule} обеспечивает
 * корректную сериализацию {@code LocalDateTime} в ISO-8601 строку вместо массива чисел.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * Настраивает in-memory STOMP broker.
     * <ul>
     *   <li>{@code /topic}, {@code /queue} — префиксы для исходящих сообщений от сервера</li>
     *   <li>{@code /app} — префикс для входящих сообщений от клиента к серверу</li>
     *   <li>{@code /user} — префикс для персональных сообщений конкретному пользователю</li>
     * </ul>
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    /**
     * Регистрирует STOMP endpoint.
     * Клиент подключается по адресу {@code ws://host:8080/ws-messenger}.
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws-messenger").setAllowedOrigins("*");
    }

    /**
     * Регистрирует кастомный Jackson конвертер с поддержкой {@code java.time}.
     * Возвращает {@code false} чтобы Spring добавил стандартные конвертеры следом.
     */
    @Override
    public boolean configureMessageConverters(List<MessageConverter> messageConverters) {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(mapper);
        messageConverters.add(converter);
        return false;
    }
}
