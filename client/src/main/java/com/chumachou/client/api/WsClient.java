package com.chumachou.client.api;

import com.chumachou.common.dto.message.MessageResponse;
import com.chumachou.client.session.SessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * STOMP WebSocket клиент для получения сообщений в реальном времени.
 * <p>
 * Жизненный цикл:
 * <ol>
 *   <li>{@link #connect()} — вызывается после логина, устанавливает соединение с сервером.
 *       JWT-токен передаётся в STOMP-заголовке {@code Authorization}.</li>
 *   <li>{@link #subscribeTo(Long, Consumer)} — вызывается при выборе чата,
 *       подписывается на топик {@code /topic/chat.{chatId}}.</li>
 *   <li>{@link #disconnect()} — вызывается при закрытии окна или logout.</li>
 * </ol>
 * <p>
 * При обрыве соединения {@code session} обнуляется. Переподключение инициируется
 * из {@code ChatFrame} через polling-таймер.
 */
public class WsClient {

    /** WebSocket endpoint сервера. */
    private static final String WS_URL = "ws://localhost:8080/ws-messenger";

    private static final Logger LOG = Logger.getLogger(WsClient.class.getName());

    private final WebSocketStompClient stompClient;
    private StompSession session;
    private StompSession.Subscription subscription;

    public WsClient() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());

        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(mapper);

        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(converter);
    }

    /**
     * Устанавливает STOMP-соединение с сервером.
     * Если соединение уже активно — ничего не делает.
     * JWT-токен берётся из {@link SessionManager} и передаётся в заголовке {@code Authorization}.
     */
    public void connect() {
        if (session != null && session.isConnected()) return;
        String token = SessionManager.getInstance().getAccessToken();

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + token);

        stompClient.connectAsync(WS_URL, new WebSocketHttpHeaders(), connectHeaders,
                new StompSessionHandlerAdapter() {
                    @Override
                    public void afterConnected(StompSession s, StompHeaders h) {
                        LOG.info("WS connected");
                        session = s;
                    }

                    @Override
                    public void handleTransportError(StompSession s, Throwable ex) {
                        LOG.warning("WS transport error: " + ex.getMessage());
                        session = null;
                    }
                });
    }

    /**
     * Подписывается на входящие сообщения конкретного чата.
     * Предыдущая подписка автоматически отменяется.
     * <p>
     * Если соединение не установлено — подписка пропускается с предупреждением в лог.
     *
     * @param chatId    идентификатор чата
     * @param onMessage callback, вызываемый при получении каждого нового сообщения
     */
    public void subscribeTo(Long chatId, Consumer<MessageResponse> onMessage) {
        unsubscribe();
        if (session == null || !session.isConnected()) {
            LOG.warning("WS not connected, skipping subscribe");
            return;
        }
        subscription = session.subscribe("/topic/chat." + chatId,
                new StompFrameHandler() {
                    @Override
                    public Type getPayloadType(StompHeaders headers) {
                        return MessageResponse.class;
                    }

                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                        onMessage.accept((MessageResponse) payload);
                    }
                });
        LOG.info("Subscribed to /topic/chat." + chatId);
    }

    /**
     * Отменяет текущую подписку на топик чата.
     * Безопасно вызывать даже если подписки нет.
     */
    public void unsubscribe() {
        if (subscription != null) {
            try { subscription.unsubscribe(); } catch (Exception ignored) {}
            subscription = null;
        }
    }

    /**
     * Полностью разрывает WebSocket-соединение.
     * Сначала отменяет подписку, затем закрывает сессию.
     */
    public void disconnect() {
        unsubscribe();
        if (session != null && session.isConnected()) {
            try { session.disconnect(); } catch (Exception ignored) {}
        }
        session = null;
    }

    /**
     * @return {@code true} если STOMP-сессия активна
     */
    public boolean isConnected() {
        return session != null && session.isConnected();
    }
}
