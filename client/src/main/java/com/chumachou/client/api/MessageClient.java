package com.chumachou.client.api;

import com.chumachou.common.dto.message.MessageResponse;
import com.chumachou.common.dto.message.SendMessageRequest;
import com.chumachou.common.dto.message.SendMessageResponse;
import com.chumachou.common.enums.MessageType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * HTTP-клиент для работы с сообщениями.
 * <p>
 * Используется только для начальной загрузки истории при открытии чата.
 * Новые сообщения в реальном времени доставляются через {@link WsClient}.
 */
public class MessageClient extends ApiClient {

    private static final String CHATS_URL    = BASE_URL + "/chats";
    private static final String MESSAGES_URL = BASE_URL + "/messages";

    /**
     * Загружает историю сообщений чата (последние 50, отсортированные по возрастанию даты).
     * <p>
     * Сервер возвращает {@code Page<MessageResponse>} в порядке убывания даты —
     * клиент разворачивает список, чтобы новые сообщения отображались снизу.
     *
     * @param chatId идентификатор чата
     * @return список сообщений в хронологическом порядке
     */
    public CompletableFuture<List<MessageResponse>> getMessages(Long chatId) {
        String url = CHATS_URL + "/" + chatId + "/messages?page=0&size=50&sort=createdAt,asc";
        LOG.info("GET messages: " + url);
        HttpRequest request = authorizedRequest(url).GET().build();
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(resp -> {
                    LOG.info("Messages response " + resp.statusCode() + ": " + resp.body());
                    if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                        try {
                            // Сервер возвращает Page<MessageResponse> — извлекаем поле "content"
                            JsonNode root = objectMapper.readTree(resp.body());
                            JsonNode content = root.has("content") ? root.get("content") : root;
                            List<MessageResponse> list = objectMapper.readValue(
                                    content.toString(),
                                    new TypeReference<List<MessageResponse>>() {});
                            // Сервер отдаёт по убыванию — разворачиваем для отображения снизу вверх
                            java.util.Collections.reverse(list);
                            LOG.info("Parsed " + list.size() + " messages");
                            return list;
                        } catch (Exception e) {
                            LOG.severe("Parse error: " + e.getMessage() + " body: " + resp.body());
                            throw new RuntimeException("Failed to parse messages", e);
                        }
                    }
                    throw new RuntimeException("HTTP " + resp.statusCode() + ": " + resp.body());
                });
    }

    /**
     * Отправляет текстовое сообщение в чат.
     * После успешной отправки сервер делает WebSocket broadcast —
     * сообщение придёт обратно через {@link WsClient}.
     *
     * @param chatId  идентификатор чата
     * @param content текст сообщения
     * @return ответ сервера с подтверждением
     */
    public CompletableFuture<SendMessageResponse> sendMessage(Long chatId, String content) {
        SendMessageRequest req = new SendMessageRequest();
        req.setChatId(chatId);
        req.setContent(content);
        req.setType(MessageType.TEXT);
        return post(MESSAGES_URL, req, SendMessageResponse.class);
    }
}
