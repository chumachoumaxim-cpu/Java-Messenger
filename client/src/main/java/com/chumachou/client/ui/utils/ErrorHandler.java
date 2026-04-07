package com.chumachou.client.ui.utils;

import javax.swing.*;
import java.awt.*;
import java.util.logging.Logger;

/**
 * Централизованный обработчик ошибок клиентского приложения.
 * <p>
 * Разворачивает цепочку {@code cause} исключения до корневой причины,
 * логирует её и показывает пользователю диалог с читаемым сообщением.
 * Все вызовы {@code JOptionPane} выполняются в EDT через {@code SwingUtilities.invokeLater}.
 */
public class ErrorHandler {

    private static final Logger LOG = Logger.getLogger(ErrorHandler.class.getName());

    /**
     * Обрабатывает исключение: логирует и показывает диалог с ошибкой.
     *
     * @param parent  родительский компонент для диалога
     * @param context название операции (отображается в заголовке диалога)
     * @param ex      исключение
     */
    public static void handle(Component parent, String context, Throwable ex) {
        String msg = unwrap(ex);
        LOG.warning("[" + context + "] " + msg);
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(parent, msg, context, JOptionPane.ERROR_MESSAGE));
    }

    /**
     * Показывает диалог с произвольным сообщением об ошибке.
     *
     * @param parent  родительский компонент для диалога
     * @param context название операции
     * @param message текст ошибки
     */
    public static void handle(Component parent, String context, String message) {
        LOG.warning("[" + context + "] " + message);
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(parent, message, context, JOptionPane.ERROR_MESSAGE));
    }

    /**
     * Разворачивает цепочку {@code cause} и возвращает наиболее информативное сообщение.
     * Скрывает технические детали вроде {@code "Failed to parse response:"}.
     *
     * @param ex исходное исключение
     * @return читаемое сообщение об ошибке
     */
    private static String unwrap(Throwable ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) cause = cause.getCause();
        String msg = cause.getMessage();
        if (msg == null || msg.isBlank()) return "Unknown error";
        if (msg.startsWith("Failed to parse response:")) {
            return "Server returned unexpected data. Check logs for details.";
        }
        return msg;
    }
}
