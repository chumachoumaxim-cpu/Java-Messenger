package com.chumachou.client.api;

import com.chumachou.client.session.SessionManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

/**
 * Базовый HTTP-клиент для взаимодействия с REST API сервера.
 * <p>
 * Все специализированные клиенты ({@link AuthClient}, {@link ChatClient} и др.)
 * наследуют этот класс и используют его методы {@link #get}, {@link #post}
 * и {@link #authorizedRequest} для выполнения запросов.
 * <p>
 * Особенности:
 * <ul>
 *   <li>Автоматически добавляет JWT-токен в заголовок {@code Authorization: Bearer ...}</li>
 *   <li>При получении 401/403 очищает сессию — пользователь будет перенаправлен на логин</li>
 *   <li>Не падает на неизвестных JSON-полях ({@code FAIL_ON_UNKNOWN_PROPERTIES = false})</li>
 *   <li>Все запросы выполняются асинхронно через {@link CompletableFuture}</li>
 * </ul>
 */
public class ApiClient {

    /** Базовый URL сервера. Меняется здесь при деплое на другой хост. */
    public static final String BASE_URL = "http://localhost:8080/api";

    protected static final Logger LOG = Logger.getLogger(ApiClient.class.getName());

    protected final HttpClient httpClient;
    protected final ObjectMapper objectMapper;

    public ApiClient() {
        this.httpClient = HttpClient.newBuilder().build();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.configure(
                com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * Создаёт builder HTTP-запроса с предустановленными заголовками:
     * {@code Content-Type: application/json} и {@code Authorization: Bearer <token>}.
     *
     * @param url целевой URL
     * @return builder для дальнейшей настройки запроса
     */
    protected HttpRequest.Builder authorizedRequest(String url) {
        String token = SessionManager.getInstance().getAccessToken();
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token);
    }

    /**
     * Выполняет асинхронный POST-запрос с сериализацией тела в JSON.
     *
     * @param url          целевой URL
     * @param body         объект, который будет сериализован в JSON
     * @param responseType класс ожидаемого ответа
     * @param <T>          тип ответа
     * @return {@link CompletableFuture} с десериализованным ответом
     */
    protected <T> CompletableFuture<T> post(String url, Object body, Class<T> responseType) {
        try {
            String json = objectMapper.writeValueAsString(body);
            LOG.info("POST " + url + " -> " + json);
            HttpRequest request = authorizedRequest(url)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(resp -> parseOrThrow(resp, responseType));
        } catch (Exception e) {
            LOG.severe("POST " + url + " failed to build request: " + e.getMessage());
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Выполняет асинхронный GET-запрос.
     *
     * @param url          целевой URL
     * @param responseType класс ожидаемого ответа
     * @param <T>          тип ответа
     * @return {@link CompletableFuture} с десериализованным ответом
     */
    protected <T> CompletableFuture<T> get(String url, Class<T> responseType) {
        LOG.info("GET " + url);
        HttpRequest request = authorizedRequest(url).GET().build();
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(resp -> parseOrThrow(resp, responseType));
    }

    /**
     * Десериализует тело ответа в объект нужного типа.
     * При статусе 401/403 очищает сессию.
     * При любом не-2xx статусе бросает {@link RuntimeException} с читаемым сообщением.
     *
     * @param resp HTTP-ответ
     * @param type класс для десериализации
     * @param <T>  тип результата
     * @return десериализованный объект
     */
    protected <T> T parseOrThrow(HttpResponse<String> resp, Class<T> type) {
        LOG.info("Response " + resp.statusCode() + " <- " + resp.body());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            try {
                return objectMapper.readValue(resp.body(), type);
            } catch (Exception e) {
                LOG.severe("Parse error for type " + type.getSimpleName() + ": " + e.getMessage());
                throw new RuntimeException("Failed to parse response: " + resp.body(), e);
            }
        }
        if (resp.statusCode() == 401 || resp.statusCode() == 403) {
            com.chumachou.client.session.SessionManager.getInstance().clear();
        }
        throw new RuntimeException(extractErrorMessage(resp.statusCode(), resp.body()));
    }

    /**
     * Извлекает читаемое сообщение об ошибке из тела ответа.
     * Пытается распарсить JSON и найти поля {@code message} или {@code error}.
     *
     * @param status HTTP-статус
     * @param body   тело ответа
     * @return строка с описанием ошибки
     */
    private String extractErrorMessage(int status, String body) {
        try {
            JsonNode node = objectMapper.readTree(body);
            if (node.has("message")) return node.get("message").asText();
            if (node.has("error"))   return node.get("error").asText();
        } catch (Exception ignored) {}
        return "HTTP " + status + (body != null && !body.isBlank() ? ": " + body : "");
    }
}
