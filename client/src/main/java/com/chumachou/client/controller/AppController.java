package com.chumachou.client.controller;

import com.chumachou.client.api.UserClient;
import com.chumachou.client.session.SessionManager;
import com.chumachou.client.ui.frames.ChatFrame;
import com.chumachou.client.ui.frames.LoginFrame;

/**
 * Главный контроллер приложения. Управляет навигацией между экранами
 * и жизненным циклом фреймов.
 * <p>
 * Точка входа — {@link #startApp()}, вызывается из {@code MessengerApp.main()}.
 */
public class AppController {

    private LoginFrame loginFrame;
    private ChatFrame  chatFrame;
    private final UserClient userClient = new UserClient();

    /**
     * Запускает приложение — показывает экран логина.
     */
    public void startApp() {
        showLogin();
    }

    /**
     * Переходит на экран логина. Если {@link ChatFrame} был открыт — закрывает его.
     */
    public void showLogin() {
        if (chatFrame != null) { chatFrame.dispose(); chatFrame = null; }
        loginFrame = new LoginFrame(this);
        loginFrame.setVisible(true);
    }

    /**
     * Вызывается после успешной аутентификации.
     * Закрывает {@link LoginFrame}, подгружает displayName с сервера
     * и открывает {@link ChatFrame}.
     */
    public void onLoginSuccess() {
        if (loginFrame != null) { loginFrame.dispose(); loginFrame = null; }

        // Обновляем displayName из профиля — по умолчанию там логин
        userClient.getMe()
                .thenAccept(user -> {
                    if (user.getDisplayName() != null && !user.getDisplayName().isBlank()) {
                        SessionManager.getInstance().setDisplayName(user.getDisplayName());
                    }
                })
                .exceptionally(ex -> null);

        chatFrame = new ChatFrame(this);
        chatFrame.setVisible(true);
    }

    /**
     * Выполняет logout: очищает сессию и возвращает на экран логина.
     */
    public void logout() {
        SessionManager.getInstance().clear();
        showLogin();
    }
}
