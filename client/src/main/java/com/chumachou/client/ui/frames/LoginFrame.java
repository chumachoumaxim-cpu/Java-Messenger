package com.chumachou.client.ui.frames;

import com.chumachou.client.api.AuthClient;
import com.chumachou.client.controller.AppController;
import com.chumachou.common.dto.auth.LoginRequest;
import com.chumachou.common.dto.auth.RegisterRequest;
import com.chumachou.client.session.SessionManager;
import com.chumachou.client.ui.utils.ErrorHandler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class LoginFrame extends JFrame {

    private static final Color BG_LEFT     = new Color(24, 54, 100);
    private static final Color BG_RIGHT    = new Color(17, 25, 35);
    private static final Color CARD_BG     = new Color(23, 33, 43);
    private static final Color FIELD_BG    = new Color(30, 43, 58);
    private static final Color BORDER_CLR  = new Color(45, 65, 85);
    private static final Color BORDER_FOC  = new Color(42, 130, 228);
    private static final Color ACCENT      = new Color(42, 130, 228);
    private static final Color ACCENT_HOV  = new Color(60, 150, 245);
    private static final Color GREEN       = new Color(40, 167, 100);
    private static final Color GREEN_HOV   = new Color(55, 190, 120);
    private static final Color TEXT        = new Color(220, 221, 222);
    private static final Color TEXT_HINT   = new Color(100, 115, 130);
    private static final Font  FONT_TITLE  = new Font("SansSerif", Font.BOLD, 24);
    private static final Font  FONT_INPUT  = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font  FONT_LABEL  = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font  FONT_BTN    = new Font("SansSerif", Font.BOLD, 14);
    private static final Logger LOG        = Logger.getLogger(LoginFrame.class.getName());

    private final AppController controller;
    private final AuthClient    authClient = new AuthClient();

    private JTextField     loginField;
    private JPasswordField passwordField;
    private JButton        loginButton;
    private JTextField     regLoginField;
    private JTextField     regEmailField;
    private JPasswordField regPasswordField;
    private JButton        registerButton;

    private JPanel     loginTab, registerTab;
    private CardLayout cardLayout;
    private JPanel     cardPanel;

    public LoginFrame(AppController controller) {
        this.controller = controller;
        setTitle("Messenger");
        setSize(860, 560);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());

        // Left animated panel
        AnimatedPanel left = new AnimatedPanel();
        left.setPreferredSize(new Dimension(380, 0));
        add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(BG_RIGHT);

        JPanel card = buildCard();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.fill = GridBagConstraints.NONE;
        right.add(card, gbc);

        add(right, BorderLayout.CENTER);
    }

    private JPanel buildCard() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(32, 36, 32, 36));
        card.setPreferredSize(new Dimension(360, 460));
        card.setMaximumSize(new Dimension(360, 460));

        // Logo
        JLabel logo = new JLabel("✈  Messenger");
        logo.setFont(FONT_TITLE);
        logo.setForeground(ACCENT);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(logo);
        card.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("Fast. Simple. Secure.");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(TEXT_HINT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);
        card.add(Box.createVerticalStrut(24));

        // Tabs
        card.add(buildTabBar());
        card.add(Box.createVerticalStrut(22));

        // Content
        cardLayout = new CardLayout();
        cardPanel  = new JPanel(cardLayout);
        cardPanel.setOpaque(false);
        cardPanel.add(buildLoginPanel(),    "login");
        cardPanel.add(buildRegisterPanel(), "register");
        card.add(cardPanel);

        return card;
    }

    // ── TABS ─────────────────────────────────────────────────────────────────

    private JPanel buildTabBar() {
        JPanel bar = new JPanel(new GridLayout(1, 2)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        bar.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginTab    = buildTab("Sign In",  true);
        registerTab = buildTab("Register", false);
        bar.add(loginTab);
        bar.add(registerTab);
        return bar;
    }

    private JPanel buildTab(String text, boolean active) {
        JPanel[] ref = {null};
        JPanel tab = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (Boolean.TRUE.equals(ref[0].getClientProperty("active"))) {
                    g2.setColor(ACCENT);
                    g2.fill(new RoundRectangle2D.Float(3, 3, getWidth()-6, getHeight()-6, 8, 8));
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        ref[0] = tab;
        tab.setOpaque(false);
        tab.putClientProperty("active", active);
        tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(active ? Color.WHITE : TEXT_HINT);
        tab.add(lbl);

        tab.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                boolean isLogin = text.equals("Sign In");
                loginTab.putClientProperty("active", isLogin);
                registerTab.putClientProperty("active", !isLogin);
                ((JLabel) loginTab.getComponent(0)).setForeground(isLogin ? Color.WHITE : TEXT_HINT);
                ((JLabel) registerTab.getComponent(0)).setForeground(!isLogin ? Color.WHITE : TEXT_HINT);
                loginTab.repaint(); registerTab.repaint();
                cardLayout.show(cardPanel, isLogin ? "login" : "register");
            }
        });
        return tab;
    }

    // ── FORMS ─────────────────────────────────────────────────────────────────

    private JPanel buildLoginPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        loginField    = inputField("Username");
        passwordField = passField("Password");
        loginButton   = accentBtn("Sign In", ACCENT, ACCENT_HOV);

        GridBagConstraints gbc = fullWidthGbc();
        gbc.gridy = 0; p.add(fieldLabel("Username"), gbc);
        gbc.gridy = 1; p.add(loginField, gbc);
        gbc.gridy = 2; p.add(Box.createVerticalStrut(4), gbc);
        gbc.gridy = 3; p.add(fieldLabel("Password"), gbc);
        gbc.gridy = 4; p.add(passwordField, gbc);
        gbc.gridy = 5; p.add(Box.createVerticalStrut(16), gbc);
        gbc.gridy = 6; p.add(loginButton, gbc);

        loginButton.addActionListener(e -> performLogin());
        passwordField.addActionListener(e -> performLogin());
        return p;
    }

    private JPanel buildRegisterPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        regLoginField    = inputField("Choose a username");
        regEmailField    = inputField("your@email.com");
        regPasswordField = passField("At least 6 characters");
        registerButton   = accentBtn("Create Account", GREEN, GREEN_HOV);

        GridBagConstraints gbc = fullWidthGbc();
        gbc.gridy = 0; p.add(fieldLabel("Username"), gbc);
        gbc.gridy = 1; p.add(regLoginField, gbc);
        gbc.gridy = 2; p.add(Box.createVerticalStrut(4), gbc);
        gbc.gridy = 3; p.add(fieldLabel("Email"), gbc);
        gbc.gridy = 4; p.add(regEmailField, gbc);
        gbc.gridy = 5; p.add(Box.createVerticalStrut(4), gbc);
        gbc.gridy = 6; p.add(fieldLabel("Password"), gbc);
        gbc.gridy = 7; p.add(regPasswordField, gbc);
        gbc.gridy = 8; p.add(Box.createVerticalStrut(16), gbc);
        gbc.gridy = 9; p.add(registerButton, gbc);

        registerButton.addActionListener(e -> performRegister());
        return p;
    }

    private GridBagConstraints fullWidthGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(2, 0, 2, 0);
        return gbc;
    }

    // ── ACTIONS ───────────────────────────────────────────────────────────────

    private void performLogin() {
        String login = loginField.getText().trim();
        String pass  = new String(passwordField.getPassword());
        if (login.isEmpty() || pass.isEmpty()) { ErrorHandler.handle(this, "Sign In", "Fill in all fields."); return; }
        loginButton.setEnabled(false); loginButton.setText("Signing in...");
        LoginRequest req = new LoginRequest();
        req.setLogin(login); req.setPassword(pass);
        authClient.login(req)
                .thenAccept(resp -> {
                    LOG.info("Login success for: " + login);
                    SessionManager.getInstance().updateSession(resp, login);
                    SwingUtilities.invokeLater(() -> controller.onLoginSuccess());
                })
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> {
                        ErrorHandler.handle(this, "Sign In", ex);
                        loginButton.setEnabled(true); loginButton.setText("Sign In");
                    });
                    return null;
                });
    }

    private void performRegister() {
        String login = regLoginField.getText().trim();
        String email = regEmailField.getText().trim();
        String pass  = new String(regPasswordField.getPassword());
        if (login.isEmpty() || email.isEmpty() || pass.isEmpty()) { ErrorHandler.handle(this, "Register", "Fill in all fields."); return; }
        registerButton.setEnabled(false); registerButton.setText("Creating...");
        RegisterRequest req = new RegisterRequest();
        req.setLogin(login); req.setEmail(email); req.setPassword(pass);
        authClient.register(req)
                .thenAccept(resp -> {
                    LOG.info("Register success for: " + login);
                    SessionManager.getInstance().updateSession(resp, login);
                    SwingUtilities.invokeLater(() -> controller.onLoginSuccess());
                })
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> {
                        ErrorHandler.handle(this, "Register", ex);
                        registerButton.setEnabled(true); registerButton.setText("Create Account");
                    });
                    return null;
                });
    }

    // ── COMPONENT HELPERS ─────────────────────────────────────────────────────

    private JPanel panel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    private void addRow(JPanel p, Component c, GridBagConstraints gbc, int y) {
        gbc.gridy = y;
        p.add(c, gbc);
    }

    private Component vstrut(int h) {
        return Box.createVerticalStrut(h);
    }

    private JTextField inputField(String placeholder) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        styleInput(f, placeholder);
        return f;
    }

    private JPasswordField passField(String placeholder) {
        JPasswordField f = new JPasswordField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        styleInput(f, placeholder);
        return f;
    }

    private void styleInput(JTextField f, String placeholder) {
        f.setOpaque(false);
        f.setForeground(TEXT);
        f.setCaretColor(ACCENT);
        f.setFont(FONT_INPUT);
        f.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(10, BORDER_CLR), new EmptyBorder(9, 13, 9, 13)));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        f.setAlignmentX(Component.CENTER_ALIGNMENT);
        f.putClientProperty("JTextField.placeholderText", placeholder);
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(10, BORDER_FOC), new EmptyBorder(9, 13, 9, 13)));
            }
            @Override public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(10, BORDER_CLR), new EmptyBorder(9, 13, 9, 13)));
            }
        });
    }

    private JButton accentBtn(String text, Color bg, Color hover) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(!isEnabled() ? new Color(55,70,85) : getModel().isRollover() ? hover : bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setOpaque(false); b.setContentAreaFilled(false); b.setBorderPainted(false);
        b.setForeground(Color.WHITE);
        b.setFont(FONT_BTN);
        b.setBorder(new EmptyBorder(11, 20, 11, 20));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        return b;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_HINT);
        l.setFont(FONT_LABEL);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    // ── ROUNDED BORDER ────────────────────────────────────────────────────────

    private static class RoundedBorder implements javax.swing.border.Border {
        private final int radius; private final Color color;
        RoundedBorder(int r, Color c) { radius = r; color = c; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.draw(new RoundRectangle2D.Float(x, y, w-1, h-1, radius, radius));
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(0,0,0,0); }
        @Override public boolean isBorderOpaque() { return false; }
    }

    // ── ANIMATED LEFT PANEL ───────────────────────────────────────────────────

    static class AnimatedPanel extends JPanel {

        private static final String[] MESSAGES = {
            "Hey! 👋", "How are you?", "Sounds great!",
            "On my way 🚀", "See you soon!", "Let's go 🎉",
            "👍", "Sure thing!", "Miss you ❤️",
            "lol 😂", "That's awesome!", "Be right back"
        };

        private static class Bubble {
            float x, y, speed;
            int w, h;
            String text;
            Color color;
            float alpha = 0f;
            boolean fadingIn = true;

            Bubble(int panelW, int panelH, Random rnd) {
                reset(panelW, panelH, rnd);
                y = rnd.nextInt(panelH); // random start position
                alpha = rnd.nextFloat();
            }

            void reset(int panelW, int panelH, Random rnd) {
                text  = MESSAGES[rnd.nextInt(MESSAGES.length)];
                speed = 0.4f + rnd.nextFloat() * 0.5f;
                w     = 80 + rnd.nextInt(100);
                h     = 34;
                x     = 20 + rnd.nextInt(Math.max(1, panelW - w - 40));
                y     = panelH + 10;
                alpha = 0f;
                fadingIn = true;
                Color[] palette = {
                    new Color(42, 130, 228), new Color(30, 100, 180),
                    new Color(20, 80, 150),  new Color(50, 110, 200)
                };
                color = palette[rnd.nextInt(palette.length)];
            }
        }

        private final List<Bubble> bubbles = new ArrayList<>();
        private final Random rnd = new Random();
        private javax.swing.Timer timer;

        AnimatedPanel() {
            setBackground(BG_LEFT);
            setLayout(null);
        }

        @Override public void addNotify() {
            super.addNotify();
            // Init bubbles after panel has size
            SwingUtilities.invokeLater(() -> {
                for (int i = 0; i < 10; i++) bubbles.add(new Bubble(getWidth(), getHeight(), rnd));
                timer = new javax.swing.Timer(30, e -> tick());
                timer.start();
            });
        }

        @Override public void removeNotify() {
            if (timer != null) timer.stop();
            super.removeNotify();
        }

        private void tick() {
            int W = getWidth(), H = getHeight();
            for (Bubble b : bubbles) {
                b.y -= b.speed;
                if (b.fadingIn) {
                    b.alpha = Math.min(1f, b.alpha + 0.015f);
                    if (b.alpha >= 1f) b.fadingIn = false;
                } else if (b.y < H * 0.3f) {
                    b.alpha = Math.max(0f, b.alpha - 0.012f);
                }
                if (b.y < -b.h - 10) b.reset(W, H, rnd);
            }
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Gradient overlay
            GradientPaint gp = new GradientPaint(
                    0, 0, new Color(10, 30, 60),
                    0, getHeight(), new Color(5, 15, 35));
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Title
            g2.setFont(new Font("SansSerif", Font.BOLD, 28));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            String title = "✈ Messenger";
            g2.drawString(title, (getWidth() - fm.stringWidth(title)) / 2, 60);

            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g2.setColor(new Color(160, 190, 220));
            String sub = "Connect with anyone, anywhere";
            fm = g2.getFontMetrics();
            g2.drawString(sub, (getWidth() - fm.stringWidth(sub)) / 2, 86);

            // Bubbles
            Font bubbleFont = new Font("SansSerif", Font.PLAIN, 13);
            g2.setFont(bubbleFont);
            for (Bubble b : bubbles) {
                if (b.alpha <= 0) continue;
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, b.alpha));
                g2.setColor(b.color);
                g2.fill(new RoundRectangle2D.Float(b.x, b.y, b.w, b.h, 16, 16));
                g2.setColor(Color.WHITE);
                fm = g2.getFontMetrics();
                int tx = (int) b.x + (b.w - fm.stringWidth(b.text)) / 2;
                int ty = (int) b.y + (b.h + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(b.text, tx, ty);
            }

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
            g2.dispose();
        }
    }
}
