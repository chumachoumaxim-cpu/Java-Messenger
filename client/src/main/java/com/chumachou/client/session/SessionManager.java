package com.chumachou.client.session;

import com.chumachou.common.dto.auth.AuthResponse;
import lombok.Getter;

/**
 * Синглтон, хранящий состояние текущей сессии пользователя.
 * <p>
 * Инициализируется после успешного логина через {@link #updateSession},
 * очищается при logout через {@link #clear}.
 * <p>
 * {@code displayName} изначально равен логину и обновляется после
 * загрузки профиля с сервера ({@code /api/users/me}).
 */
public class SessionManager {

    private static SessionManager instance;

    /** JWT access token для авторизации HTTP и WebSocket запросов. */
    @Getter private String accessToken;

    /** Логин текущего пользователя — используется как идентификатор в UI. */
    @Getter private String currentUser;

    /** Отображаемое имя пользователя. По умолчанию равно логину. */
    @Getter private String displayName;

    private SessionManager() {}

    /**
     * @return единственный экземпляр {@code SessionManager}
     */
    public static SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    /**
     * Сохраняет токены и логин после успешной аутентификации.
     *
     * @param response ответ сервера с токенами
     * @param login    логин пользователя
     */
    public void updateSession(AuthResponse response, String login) {
        this.accessToken = response.getAccessToken();
        this.currentUser = login;
        this.displayName = login;
    }

    /**
     * Обновляет отображаемое имя после загрузки профиля с сервера.
     *
     * @param name отображаемое имя
     */
    public void setDisplayName(String name) {
        this.displayName = name;
    }

    /**
     * @return {@code true} если пользователь аутентифицирован
     */
    public boolean isLoggedIn() {
        return accessToken != null;
    }

    /**
     * Полностью очищает сессию. Вызывается при logout или получении 401/403 от сервера.
     */
    public void clear() {
        this.accessToken = null;
        this.currentUser = null;
        this.displayName = null;
    }
}
