package com.chumachou.client;

import com.chumachou.client.controller.AppController;
import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;
import java.util.logging.*;

public class MessengerApp {
    public static void main(String[] args) {
        setupLogging();

        try {
            UIManager.setLookAndFeel(new FlatDarkLaf());
        } catch (Exception ex) {
            System.err.println("Failed to initialize FlatLaf");
        }
        SwingUtilities.invokeLater(() -> new AppController().startApp());
    }

    private static void setupLogging() {
        Logger root = Logger.getLogger("");
        root.setLevel(Level.WARNING);

        for (Handler h : root.getHandlers()) root.removeHandler(h);

        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.ALL);
        handler.setFormatter(new SimpleFormatter() {
            @Override
            public String format(LogRecord r) {
                return String.format("[%s] %s: %s%n",
                        r.getLevel().getName(),
                        r.getLoggerName().replaceAll(".*\\.", ""),
                        r.getMessage());
            }
        });
        root.addHandler(handler);

        Logger appLogger = Logger.getLogger("com.chumachou");
        appLogger.setLevel(Level.INFO);
    }
}
