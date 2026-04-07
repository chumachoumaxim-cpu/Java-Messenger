package com.chumachou.client.ui.frames;

import com.chumachou.client.api.ChatClient;
import com.chumachou.client.api.MessageClient;
import com.chumachou.client.api.UserClient;
import com.chumachou.client.api.WsClient;
import com.chumachou.client.controller.AppController;
import com.chumachou.common.dto.chat.ChatResponse;
import com.chumachou.common.dto.chat.CreateChatRequest;
import com.chumachou.common.dto.message.MessageResponse;
import com.chumachou.common.dto.user.UserSummary;
import com.chumachou.common.enums.ChatType;
import com.chumachou.client.session.SessionManager;
import com.chumachou.client.ui.utils.ErrorHandler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class ChatFrame extends JFrame {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color BG_LEFT      = new Color(21, 31, 42);
    private static final Color BG_RIGHT     = new Color(14, 22, 33);
    private static final Color BG_HEADER    = new Color(21, 31, 42);
    private static final Color BG_INPUT_BAR = new Color(21, 31, 42);
    private static final Color BG_MSG_OUT   = new Color(42, 130, 228);
    private static final Color BG_MSG_IN    = new Color(30, 44, 58);
    private static final Color BG_CHAT_SEL  = new Color(38, 72, 110);
    private static final Color BG_CHAT_HOV  = new Color(30, 44, 58);
    private static final Color BG_INPUT     = new Color(30, 44, 58);
    private static final Color TEXT_PRIMARY = new Color(220, 221, 222);
    private static final Color TEXT_SEC     = new Color(110, 125, 140);
    private static final Color ACCENT       = new Color(42, 130, 228);
    private static final Color DIVIDER      = new Color(26, 38, 50);
    private static final Color SEND_BTN     = new Color(42, 130, 228);
    private static final Font  FONT         = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font  FONT_BOLD    = new Font("SansSerif", Font.BOLD, 14);
    private static final Font  FONT_SMALL   = new Font("SansSerif", Font.PLAIN, 12);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Logger LOG = Logger.getLogger(ChatFrame.class.getName());

    private final AppController controller;
    private final ChatClient    chatClient    = new ChatClient();
    private final MessageClient messageClient = new MessageClient();
    private final UserClient    userClient    = new UserClient();
    private final WsClient      wsClient      = new WsClient();

    private List<ChatResponse>    chats           = new ArrayList<>();
    private ChatResponse          selectedChat    = null;
    private List<MessageResponse> currentMessages = new ArrayList<>();
    private javax.swing.Timer     pollingTimer;
    private final Map<Long, String> chatDisplayNames = new ConcurrentHashMap<>();

    private JPanel      chatListPanel;
    private JLabel      headerTitle;
    private JLabel      headerSubtitle;
    private JPanel      headerAvatarPanel;
    private MessagesCanvas messagesPanel;
    private JScrollPane messagesScroll;
    private JTextField  messageInput;
    private JButton     sendButton;

    public ChatFrame(AppController controller) {
        this.controller = controller;
        setTitle("Messenger");
        setSize(1060, 700);
        setMinimumSize(new Dimension(720, 520));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        initUI();
        loadChats();
        wsClient.connect();
        startPolling();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_RIGHT);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftPanel(), buildRightPanel());
        split.setDividerLocation(310);
        split.setDividerSize(1);
        split.setBorder(null);
        split.setBackground(DIVIDER);
        add(split, BorderLayout.CENTER);
    }

    // ── LEFT PANEL ────────────────────────────────────────────────────────────

    private JPanel buildLeftPanel() {
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(BG_LEFT);
        left.setPreferredSize(new Dimension(310, 0));
        left.add(buildLeftHeader(), BorderLayout.NORTH);

        chatListPanel = new JPanel();
        chatListPanel.setLayout(new BoxLayout(chatListPanel, BoxLayout.Y_AXIS));
        chatListPanel.setBackground(BG_LEFT);

        JScrollPane scroll = new JScrollPane(chatListPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(BG_LEFT);
        left.add(scroll, BorderLayout.CENTER);
        return left;
    }

    private JPanel buildLeftHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(BG_HEADER);
        header.setBorder(new EmptyBorder(14, 14, 10, 14));

        // My avatar
        String me = SessionManager.getInstance().getCurrentUser();
        JPanel myAvatar = makeAvatar(me, 36);
        myAvatar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        myAvatar.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { showProfileDialog(); }
        });

        // Search field
        JTextField search = new JTextField();
        search.setBackground(BG_INPUT);
        search.setForeground(TEXT_PRIMARY);
        search.setCaretColor(ACCENT);
        search.setFont(FONT_SMALL);
        search.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(8, DIVIDER),
                new EmptyBorder(6, 10, 6, 10)));
        search.putClientProperty("JTextField.placeholderText", "🔍  Search");

        // New chat button
        JButton newChat = roundButton("+", ACCENT, 34);
        newChat.setFont(new Font("SansSerif", Font.BOLD, 20));
        newChat.setToolTipText("New chat");
        newChat.addActionListener(e -> showNewChatDialog());


        JPanel newChatWrap = new JPanel(new GridBagLayout());
        newChatWrap.setOpaque(false);
        newChatWrap.setPreferredSize(new Dimension(44, 34));
        newChatWrap.add(newChat);

        JPanel right = new JPanel(new BorderLayout(6, 0));
        right.setOpaque(false);
        right.add(search, BorderLayout.CENTER);
        right.add(newChatWrap, BorderLayout.EAST);

        header.add(myAvatar, BorderLayout.WEST);
        header.add(right, BorderLayout.CENTER);

        // Bottom divider
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(header, BorderLayout.CENTER);
        wrap.add(hLine(), BorderLayout.SOUTH);
        return wrap;
    }

    // ── RIGHT PANEL ───────────────────────────────────────────────────────────

    private JPanel buildRightPanel() {
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(BG_RIGHT);
        right.add(buildChatHeader(), BorderLayout.NORTH);

        messagesPanel = new MessagesCanvas();
        messagesScroll = new JScrollPane(messagesPanel);
        messagesScroll.setBorder(null);
        messagesScroll.getVerticalScrollBar().setUnitIncrement(16);
        messagesScroll.setBackground(BG_RIGHT);
        right.add(messagesScroll, BorderLayout.CENTER);
        right.add(buildInputBar(), BorderLayout.SOUTH);
        return right;
    }

    private JPanel buildChatHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(BG_HEADER);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        header.setPreferredSize(new Dimension(0, 60));

        // Avatar placeholder
        headerAvatarPanel = new JPanel(new BorderLayout());
        headerAvatarPanel.setOpaque(false);
        headerAvatarPanel.setPreferredSize(new Dimension(40, 40));

        // Title + subtitle
        JPanel titleBlock = new JPanel();
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.setOpaque(false);

        headerTitle = new JLabel("Select a chat");
        headerTitle.setForeground(TEXT_PRIMARY);
        headerTitle.setFont(FONT_BOLD);

        headerSubtitle = new JLabel(" ");
        headerSubtitle.setForeground(TEXT_SEC);
        headerSubtitle.setFont(FONT_SMALL);

        titleBlock.add(headerTitle);
        titleBlock.add(headerSubtitle);

        // Right buttons
        JButton profileBtn = iconButton("⚙", "Settings");
        profileBtn.addActionListener(e -> showProfileDialog());

        JButton logoutBtn = iconButton("⏻", "Logout");
        logoutBtn.setForeground(new Color(200, 80, 80));
        logoutBtn.addActionListener(e -> controller.logout());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        btns.setOpaque(false);
        btns.add(profileBtn);
        btns.add(logoutBtn);

        header.add(headerAvatarPanel, BorderLayout.WEST);
        header.add(titleBlock, BorderLayout.CENTER);
        header.add(btns, BorderLayout.EAST);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(header, BorderLayout.CENTER);
        wrap.add(hLine(), BorderLayout.SOUTH);
        return wrap;
    }

    private JPanel buildInputBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(BG_INPUT_BAR);
        bar.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel topLine = new JPanel(new BorderLayout());
        topLine.setOpaque(false);
        topLine.add(hLine(), BorderLayout.NORTH);

        messageInput = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 22, 22));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        messageInput.setOpaque(false);
        messageInput.setForeground(TEXT_PRIMARY);
        messageInput.setCaretColor(ACCENT);
        messageInput.setFont(FONT);
        messageInput.setBorder(new EmptyBorder(10, 16, 10, 16));
        messageInput.putClientProperty("JTextField.placeholderText", "Write a message...");
        messageInput.addActionListener(e -> sendMessage());

        sendButton = new JButton("➤") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? (getModel().isRollover() ? ACCENT.brighter() : SEND_BTN) : new Color(50,70,90));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        sendButton.setOpaque(false);
        sendButton.setContentAreaFilled(false);
        sendButton.setBorderPainted(false);
        sendButton.setForeground(Color.WHITE);
        sendButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        sendButton.setPreferredSize(new Dimension(44, 44));
        sendButton.setFocusPainted(false);
        sendButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sendButton.addActionListener(e -> sendMessage());

        bar.add(messageInput, BorderLayout.CENTER);
        bar.add(sendButton, BorderLayout.EAST);
        return bar;
    }

    // ── PLACEHOLDERS ──────────────────────────────────────────────────────────

    private JPanel buildWelcomePlaceholder() {
        return centeredPlaceholder("💬", "Select a chat to start messaging");
    }

    private JPanel buildEmptyChatPlaceholder() {
        return centeredPlaceholder("🕊", "No messages yet. Say hello!");
    }

    private JPanel centeredPlaceholder(String emoji, String text) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(BG_RIGHT);
        wrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setOpaque(false);

        JLabel icon = new JLabel(emoji, SwingConstants.CENTER);
        icon.setFont(new Font("SansSerif", Font.PLAIN, 52));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setForeground(TEXT_SEC);
        lbl.setFont(new Font("SansSerif", Font.ITALIC, 14));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        inner.add(icon);
        inner.add(Box.createVerticalStrut(14));
        inner.add(lbl);
        wrapper.add(inner);
        return wrapper;
    }

    // ── CHAT LIST ─────────────────────────────────────────────────────────────

    private void loadChats() {
        chatClient.getMyChats()
                .thenAccept(list -> SwingUtilities.invokeLater(() -> {
                    LOG.info("Loaded " + list.size() + " chats");
                    chats = list;
                    renderChatList();
                    String me = SessionManager.getInstance().getCurrentUser();
                    for (ChatResponse chat : list) {
                        if ("PRIVATE".equals(chat.getType()) && !chatDisplayNames.containsKey(chat.getChatId())) {
                            loadChatDisplayName(chat.getChatId(), me);
                        }
                    }
                }))
                .exceptionally(ex -> { LOG.warning("Failed to load chats: " + ex.getMessage()); return null; });
    }

    private void loadChatDisplayName(Long chatId, String myLogin) {
        chatClient.getParticipants(chatId)
                .thenAccept(participants -> participants.stream()
                        .filter(p -> !myLogin.equals(p.getLogin()))
                        .findFirst()
                        .ifPresent(other -> {
                            String name = other.getDisplayName() != null && !other.getDisplayName().isBlank()
                                    ? other.getDisplayName() : other.getLogin();
                            chatDisplayNames.put(chatId, name);
                            SwingUtilities.invokeLater(this::renderChatList);
                        }))
                .exceptionally(ex -> null);
    }

    private String getChatTitle(ChatResponse chat) {
        if ("PRIVATE".equals(chat.getType()) && chatDisplayNames.containsKey(chat.getChatId())) {
            return chatDisplayNames.get(chat.getChatId());
        }
        return chat.getTitle() != null ? chat.getTitle() : "Chat #" + chat.getChatId();
    }

    private void renderChatList() {
        chatListPanel.removeAll();
        for (ChatResponse chat : chats) {
            chatListPanel.add(buildChatItem(chat));
        }
        chatListPanel.revalidate();
        chatListPanel.repaint();
    }

    private JPanel buildChatItem(ChatResponse chat) {
        boolean selected = selectedChat != null && selectedChat.getChatId().equals(chat.getChatId());
        String title = getChatTitle(chat);

        JPanel item = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (selected) {
                    g2.setColor(BG_CHAT_SEL);
                    g2.fill(new RoundRectangle2D.Float(4, 2, getWidth() - 8, getHeight() - 4, 10, 10));
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        item.setOpaque(false);
        item.setBorder(new EmptyBorder(8, 10, 8, 12));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        item.add(makeAvatar(title, 46), BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel nameLabel = new JLabel(title);
        nameLabel.setForeground(TEXT_PRIMARY);
        nameLabel.setFont(FONT_BOLD);

        String last = chat.getLastMessage() != null ? chat.getLastMessage() : "";
        JLabel preview = new JLabel(last.length() > 40 ? last.substring(0, 40) + "…" : last);
        preview.setForeground(TEXT_SEC);
        preview.setFont(FONT_SMALL);

        info.add(nameLabel);
        info.add(Box.createVerticalStrut(3));
        info.add(preview);

        JLabel time = new JLabel(chat.getLastMessageTime() != null
                ? chat.getLastMessageTime().format(TIME_FMT) : "");
        time.setForeground(TEXT_SEC);
        time.setFont(new Font("SansSerif", Font.PLAIN, 11));

        item.add(info, BorderLayout.CENTER);
        item.add(time, BorderLayout.EAST);

        item.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { selectChat(chat); }
            @Override public void mouseEntered(MouseEvent e) { if (!selected) { item.setBackground(BG_CHAT_HOV); item.repaint(); } }
            @Override public void mouseExited(MouseEvent e)  { if (!selected) { item.setBackground(null); item.repaint(); } }
        });
        return item;
    }

    // ── MESSAGES ──────────────────────────────────────────────────────────────

    private void selectChat(ChatResponse chat) {
        selectedChat = chat;
        String title = getChatTitle(chat);
        headerTitle.setText(title);
        headerSubtitle.setText("private chat");

        headerAvatarPanel.removeAll();
        headerAvatarPanel.add(makeAvatar(title, 40), BorderLayout.CENTER);
        headerAvatarPanel.revalidate();

        currentMessages = new ArrayList<>();
        renderMessages(false);
        renderChatList();
        loadMessages(false);

        subscribeToChat(chat.getChatId());
    }

    private void subscribeToChat(Long chatId) {
        // Если WS ещё не подключён — попробуем переподключиться
        if (!wsClient.isConnected()) {
            wsClient.connect();
            // Небольшая задержка чтобы соединение успело установиться, потом подпишемся
            new javax.swing.Timer(800, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                wsClient.subscribeTo(chatId, this::onWsMessage);
            }).start();
        } else {
            wsClient.subscribeTo(chatId, this::onWsMessage);
        }
    }

    private void onWsMessage(com.chumachou.common.dto.message.MessageResponse msg) {
        SwingUtilities.invokeLater(() -> {
            if (selectedChat != null && selectedChat.getChatId().equals(msg.getChatId())) {
                String myLogin = SessionManager.getInstance().getCurrentUser();
                if (msg.getSender() != null && myLogin.equals(msg.getSender().getLogin())) {
                    currentMessages.removeIf(m -> m.getId() == null
                            && m.getContent() != null && m.getContent().equals(msg.getContent()));
                }
                currentMessages.add(msg);
                renderMessages(false);
            }
            loadChats();
        });
    }

    private void loadMessages(boolean preserveScroll) {
        if (selectedChat == null) return;
        final Long snap = selectedChat.getChatId();
        LOG.info(">>> loadMessages called for chat " + snap);
        messageClient.getMessages(snap)
                .thenAccept(msgs -> SwingUtilities.invokeLater(() -> {
                    LOG.info(">>> Got " + msgs.size() + " messages for chat " + snap);
                    if (selectedChat != null && selectedChat.getChatId().equals(snap)) {
                        currentMessages = msgs;
                        renderMessages(preserveScroll);
                    }
                }))
                .exceptionally(ex -> { LOG.warning(">>> Failed to load messages for chat " + snap + ": " + ex.getMessage()); return null; });
    }

    private void renderMessages(boolean preserveScroll) {
        JScrollBar bar = messagesScroll.getVerticalScrollBar();
        int prevVal = bar.getValue();
        int prevMax = bar.getMaximum();

        String me = SessionManager.getInstance().getCurrentUser();
        messagesPanel.setMessages(currentMessages, me, selectedChat != null);

        SwingUtilities.invokeLater(() -> {
            if (preserveScroll && prevMax > 0) {
                bar.setValue(prevVal + (bar.getMaximum() - prevMax));
            } else {
                bar.setValue(bar.getMaximum());
            }
        });
    }

    // ── SEND ──────────────────────────────────────────────────────────────────
    private void sendMessage() {
        if (selectedChat == null) return;
        String text = messageInput.getText().trim();
        if (text.isEmpty()) return;

        messageInput.setText("");
        sendButton.setEnabled(false);

        MessageResponse optimistic = new MessageResponse();
        optimistic.setChatId(selectedChat.getChatId());
        optimistic.setContent(text);
        optimistic.setCreatedAt(LocalDateTime.now());
        UserSummary me = new UserSummary();
        me.setLogin(SessionManager.getInstance().getCurrentUser());
        optimistic.setSender(me);
        currentMessages.add(optimistic);
        renderMessages(false);

        final Long snap = selectedChat.getChatId();
        messageClient.sendMessage(snap, text)
                .thenAccept(r -> SwingUtilities.invokeLater(() -> {
                    sendButton.setEnabled(true);
                    loadChats();
                }))
                .exceptionally(ex -> {
                    ErrorHandler.handle(this, "Send Message", ex);
                    SwingUtilities.invokeLater(() -> {
                        currentMessages.remove(optimistic);
                        renderMessages(false);
                        sendButton.setEnabled(true);
                    });
                    return null;
                });
    }

    // ── NEW CHAT DIALOG ───────────────────────────────────────────────────────

    private void showNewChatDialog() {
        JDialog dialog = new JDialog(this, "New Chat", true);
        dialog.setSize(370, 300);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(BG_LEFT);
        dialog.setLayout(new BoxLayout(dialog.getContentPane(), BoxLayout.Y_AXIS));
        dialog.getRootPane().setBorder(new EmptyBorder(22, 26, 22, 26));

        JTextField loginField = dialogField("Username to chat with");
        JLabel userFoundLabel = new JLabel(" ");
        userFoundLabel.setFont(FONT_SMALL);
        userFoundLabel.setForeground(new Color(50, 180, 100));
        userFoundLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        loginField.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                String login = loginField.getText().trim();
                if (login.isEmpty()) return;
                userClient.getByLogin(login)
                        .thenAccept(user -> SwingUtilities.invokeLater(() -> {
                            userFoundLabel.setForeground(new Color(50, 180, 100));
                            userFoundLabel.setText("✓ Found: " + (user.getDisplayName() != null
                                    ? user.getDisplayName() : user.getLogin()));
                        }))
                        .exceptionally(ex -> {
                            SwingUtilities.invokeLater(() -> {
                                userFoundLabel.setForeground(new Color(220, 80, 80));
                                userFoundLabel.setText("✗ User not found");
                            });
                            return null;
                        });
            }
        });

        JTextField titleField = dialogField("Chat title (leave empty = use username)");
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"PRIVATE", "GROUP"});
        typeBox.setBackground(BG_INPUT);
        typeBox.setForeground(TEXT_PRIMARY);
        typeBox.setFont(FONT);
        typeBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        typeBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton create = dialogButton("Create Chat", ACCENT);
        create.addActionListener(e -> {
            String login = loginField.getText().trim();
            if (login.isEmpty()) { ErrorHandler.handle(dialog, "New Chat", "Enter a username."); return; }
            String t = titleField.getText().trim();
            CreateChatRequest req = new CreateChatRequest();
            req.setParticipantLogins(List.of(login));
            req.setTitle(t.isEmpty() ? login : t);
            req.setType(ChatType.valueOf((String) typeBox.getSelectedItem()));
            create.setEnabled(false);
            chatClient.createChat(req)
                    .thenAccept(r -> SwingUtilities.invokeLater(() -> { dialog.dispose(); loadChats(); }))
                    .exceptionally(ex -> {
                        ErrorHandler.handle(dialog, "Create Chat", ex);
                        SwingUtilities.invokeLater(() -> create.setEnabled(true));
                        return null;
                    });
        });

        dialog.add(dialogHint("Participant login:")); dialog.add(Box.createVerticalStrut(4));
        dialog.add(loginField);                       dialog.add(Box.createVerticalStrut(2));
        dialog.add(userFoundLabel);                   dialog.add(Box.createVerticalStrut(8));
        dialog.add(dialogHint("Title (optional):"));  dialog.add(Box.createVerticalStrut(4));
        dialog.add(titleField);                       dialog.add(Box.createVerticalStrut(10));
        dialog.add(dialogHint("Type:"));              dialog.add(Box.createVerticalStrut(4));
        dialog.add(typeBox);                          dialog.add(Box.createVerticalStrut(18));
        dialog.add(create);
        dialog.setVisible(true);
    }

    // ── PROFILE DIALOG ────────────────────────────────────────────────────────

    private void showProfileDialog() {
        JDialog dialog = new JDialog(this, "Profile", true);
        dialog.setSize(340, 290);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(BG_LEFT);
        dialog.setLayout(new BoxLayout(dialog.getContentPane(), BoxLayout.Y_AXIS));
        dialog.getRootPane().setBorder(new EmptyBorder(24, 28, 24, 28));

        SessionManager session = SessionManager.getInstance();

        JLabel title = new JLabel("My Profile");
        title.setForeground(TEXT_PRIMARY);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel loginLbl = new JLabel("Login: " + session.getCurrentUser());
        loginLbl.setForeground(TEXT_SEC); loginLbl.setFont(FONT); loginLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel nameLbl = new JLabel("Display name: " + session.getDisplayName());
        nameLbl.setForeground(TEXT_SEC); nameLbl.setFont(FONT); nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        userClient.getMe().thenAccept(user -> SwingUtilities.invokeLater(() -> {
            loginLbl.setText("Login: " + user.getLogin());
            nameLbl.setText("Display name: " + (user.getDisplayName() != null ? user.getDisplayName() : user.getLogin()));
        })).exceptionally(ex -> null);

        JButton logoutBtn = dialogButton("Logout", new Color(55, 75, 95));
        logoutBtn.addActionListener(e -> { dialog.dispose(); controller.logout(); });

        JButton deleteBtn = dialogButton("🗑  Delete Account", new Color(170, 45, 45));
        deleteBtn.addActionListener(e -> { dialog.dispose(); showDeleteAccountDialog(); });

        dialog.add(title);      dialog.add(Box.createVerticalStrut(16));
        dialog.add(loginLbl);   dialog.add(Box.createVerticalStrut(6));
        dialog.add(nameLbl);    dialog.add(Box.createVerticalStrut(20));
        dialog.add(hLine());    dialog.add(Box.createVerticalStrut(16));
        dialog.add(logoutBtn);  dialog.add(Box.createVerticalStrut(8));
        dialog.add(deleteBtn);
        dialog.setVisible(true);
    }

    private void showDeleteAccountDialog() {
        JDialog dialog = new JDialog(this, "Delete Account", true);
        dialog.setSize(340, 210);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(BG_LEFT);
        dialog.setLayout(new BoxLayout(dialog.getContentPane(), BoxLayout.Y_AXIS));
        dialog.getRootPane().setBorder(new EmptyBorder(24, 28, 24, 28));

        JLabel warn = new JLabel("⚠  This action is irreversible!");
        warn.setForeground(new Color(220, 100, 80));
        warn.setFont(FONT_BOLD);
        warn.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField passField = new JPasswordField();
        passField.setBackground(new Color(20, 30, 40));
        passField.setForeground(TEXT_PRIMARY);
        passField.setCaretColor(ACCENT);
        passField.setFont(FONT);
        passField.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(8, DIVIDER), new EmptyBorder(8, 12, 8, 12)));
        passField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passField.putClientProperty("JTextField.placeholderText", "Confirm your password");

        JButton confirm = dialogButton("Delete my account", new Color(170, 45, 45));
        confirm.addActionListener(e -> {
            String pass = new String(passField.getPassword());
            if (pass.isEmpty()) return;
            confirm.setEnabled(false);
            userClient.deleteMe(pass)
                    .thenAccept(v -> SwingUtilities.invokeLater(() -> { dialog.dispose(); controller.logout(); }))
                    .exceptionally(ex -> {
                        ErrorHandler.handle(dialog, "Delete Account", ex);
                        SwingUtilities.invokeLater(() -> confirm.setEnabled(true));
                        return null;
                    });
        });

        dialog.add(warn);                dialog.add(Box.createVerticalStrut(14));
        dialog.add(dialogHint("Enter password to confirm:"));
        dialog.add(Box.createVerticalStrut(6));
        dialog.add(passField);           dialog.add(Box.createVerticalStrut(16));
        dialog.add(confirm);
        dialog.setVisible(true);
    }

    // ── POLLING ───────────────────────────────────────────────────────────────

    private void startPolling() {
        pollingTimer = new javax.swing.Timer(5000, e -> {
            if (!SessionManager.getInstance().isLoggedIn()) { pollingTimer.stop(); return; }
            loadChats();
            if (!wsClient.isConnected() && selectedChat != null) {
                wsClient.connect();
                subscribeToChat(selectedChat.getChatId());
            }
        });
        pollingTimer.start();
    }

    @Override
    public void dispose() {
        if (pollingTimer != null) pollingTimer.stop();
        wsClient.disconnect();
        super.dispose();
    }

    // ── UI HELPERS ────────────────────────────────────────────────────────────

    /** Круглый аватар с буквой и цветом */
    private JPanel makeAvatar(String name, int size) {
        String letter = name != null && !name.isEmpty()
                ? String.valueOf(Character.toUpperCase(name.charAt(0))) : "?";
        Color color = avatarColor(name != null ? name : "?");

        JPanel av = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Рисуем круг по меньшей стороне, центрируем
                int d = Math.min(getWidth(), getHeight());
                int x = (getWidth() - d) / 2;
                int y = (getHeight() - d) / 2;
                g2.setColor(color);
                g2.fillOval(x, y, d, d);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(size, size); }
            @Override public Dimension getMinimumSize()   { return new Dimension(size, size); }
            @Override public Dimension getMaximumSize()   { return new Dimension(size, size); }
        };
        av.setOpaque(false);

        JLabel lbl = new JLabel(letter, SwingConstants.CENTER);
        lbl.setForeground(Color.WHITE);
        lbl.setFont(new Font("SansSerif", Font.BOLD, size / 2));
        lbl.setOpaque(false);
        av.add(lbl);
        return av;
    }

    private JButton roundButton(String text, Color bg, int size) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? bg.brighter() : bg);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
            @Override public Dimension getPreferredSize() { return new Dimension(size, size); }
            @Override public Dimension getMinimumSize()   { return new Dimension(size, size); }
            @Override public Dimension getMaximumSize()   { return new Dimension(size, size); }
        };
        b.setOpaque(false); b.setContentAreaFilled(false); b.setBorderPainted(false);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton iconButton(String icon, String tooltip) {
        JButton b = new JButton(icon);
        b.setBackground(null);
        b.setForeground(TEXT_SEC);
        b.setFont(new Font("SansSerif", Font.PLAIN, 18));
        b.setBorder(new EmptyBorder(4, 8, 4, 8));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setToolTipText(tooltip);
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setForeground(TEXT_PRIMARY); }
            @Override public void mouseExited(MouseEvent e)  { b.setForeground(TEXT_SEC); }
        });
        return b;
    }

    private JTextField dialogField(String placeholder) {
        JTextField f = new JTextField();
        f.setBackground(new Color(20, 30, 40));
        f.setForeground(TEXT_PRIMARY);
        f.setCaretColor(ACCENT);
        f.setFont(FONT);
        f.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(8, DIVIDER), new EmptyBorder(8, 12, 8, 12)));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.putClientProperty("JTextField.placeholderText", placeholder);
        return f;
    }

    private JLabel dialogHint(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_SEC);
        l.setFont(FONT_SMALL);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JButton dialogButton(String text, Color bg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? (getModel().isRollover() ? bg.brighter() : bg) : new Color(50,70,90));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setOpaque(false); b.setContentAreaFilled(false); b.setBorderPainted(false);
        b.setForeground(Color.WHITE);
        b.setFont(FONT_BOLD);
        b.setBorder(new EmptyBorder(9, 16, 9, 16));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return b;
    }

    private JSeparator hLine() {
        JSeparator sep = new JSeparator();
        sep.setForeground(DIVIDER);
        sep.setBackground(DIVIDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return sep;
    }

    private Color avatarColor(String name) {
        Color[] palette = {
            new Color(42, 130, 228), new Color(40, 160, 100),
            new Color(190, 70, 70),  new Color(150, 70, 190),
            new Color(190, 130, 30), new Color(30, 150, 170)
        };
        return palette[Math.abs(name.hashCode()) % palette.length];
    }

    // ── ROUNDED BORDER ────────────────────────────────────────────────────────

    private static class RoundBorder implements javax.swing.border.Border {
        private final int radius;
        private final Color color;
        RoundBorder(int r, Color c) { radius = r; color = c; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.draw(new RoundRectangle2D.Float(x, y, w - 1, h - 1, radius, radius));
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(0,0,0,0); }
        @Override public boolean isBorderOpaque() { return false; }
    }

    // ── MESSAGES CANVAS ───────────────────────────────────────────────────────

    class MessagesCanvas extends JPanel {
        private List<MessageResponse> messages = new ArrayList<>();
        private String myLogin = "";
        private boolean chatSelected = false;

        private static final int PAD_H    = 12; // горизонтальный отступ от края
        private static final int PAD_V    = 8;  // вертикальный отступ сверху/снизу
        private static final int GAP      = 6;  // расстояние между пузырьками
        private static final int BPAD_H   = 10; // горизонтальный padding внутри пузырька
        private static final int BPAD_V   = 6;  // вертикальный padding внутри пузырька
        private static final int RADIUS   = 16;
        private static final int MAX_BUBBLE_W = 420;

        private final Font fontMsg  = new Font("SansSerif", Font.PLAIN, 14);
        private final Font fontTime = new Font("SansSerif", Font.PLAIN, 10);
        private final Font fontName = new Font("SansSerif", Font.BOLD, 11);
        private final Font fontDate = new Font("SansSerif", Font.PLAIN, 11);

        MessagesCanvas() {
            setBackground(BG_RIGHT);
            setOpaque(true);
        }

        void setMessages(List<MessageResponse> msgs, String me, boolean selected) {
            this.messages  = msgs;
            this.myLogin   = me;
            this.chatSelected = selected;
            revalidate();
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(0, calcTotalHeight());
        }

        private int calcTotalHeight() {
            if (messages.isEmpty()) return 200;
            Graphics g = getGraphics();
            if (g == null) return 200;
            int w = Math.max(getWidth(), 400);
            int y = PAD_V;
            String prevDate = null;
            for (MessageResponse msg : messages) {
                if (msg.getCreatedAt() != null) {
                    String date = msg.getCreatedAt().toLocalDate().toString();
                    if (!date.equals(prevDate)) { y += 24 + GAP; prevDate = date; }
                }
                y += bubbleHeight(g, msg, w) + GAP;
            }
            y += PAD_V;
            g.dispose();
            return y;
        }

        private int bubbleHeight(Graphics g, MessageResponse msg, int panelW) {
            boolean own = msg.getSender() != null && myLogin.equals(msg.getSender().getLogin());
            int maxW = Math.min(MAX_BUBBLE_W, panelW - PAD_H * 2 - 20);
            int innerW = maxW - BPAD_H * 2;

            FontMetrics fmMsg  = g.getFontMetrics(fontMsg);
            FontMetrics fmTime = g.getFontMetrics(fontTime);
            FontMetrics fmName = g.getFontMetrics(fontName);

            int h = BPAD_V;
            if (!own && msg.getSender() != null) h += fmName.getHeight() + 2;
            h += textHeight(fmMsg, msg.getContent() != null ? msg.getContent() : "", innerW);
            h += 2 + fmTime.getHeight();
            h += BPAD_V;
            return h;
        }

        /** Высота многострочного текста */
        private int textHeight(FontMetrics fm, String text, int maxW) {
            if (text.isEmpty()) return fm.getHeight();
            String[] words = text.split(" ");
            int lineH = fm.getHeight();
            int lines = 1, lineW = 0;
            for (String word : words) {
                int ww = fm.stringWidth(word + " ");
                if (lineW + ww > maxW && lineW > 0) { lines++; lineW = ww; }
                else lineW += ww;
            }
            // Учитываем переносы строк
            for (char c : text.toCharArray()) if (c == '\n') lines++;
            return lines * lineH;
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int W = getWidth();

            if (messages.isEmpty()) {
                String emoji = chatSelected ? "🕊" : "💬";
                String text  = chatSelected ? "No messages yet. Say hello!" : "Select a chat to start messaging";
                g.setFont(new Font("SansSerif", Font.PLAIN, 40));
                FontMetrics fm = g.getFontMetrics();
                g.setColor(TEXT_SEC);
                int ex = (W - fm.stringWidth(emoji)) / 2;
                int ey = getHeight() / 2 - 30;
                g.drawString(emoji, ex, ey);
                g.setFont(new Font("SansSerif", Font.ITALIC, 14));
                fm = g.getFontMetrics();
                g.drawString(text, (W - fm.stringWidth(text)) / 2, ey + 50);
                g.dispose();
                return;
            }

            FontMetrics fmMsg  = g.getFontMetrics(fontMsg);
            FontMetrics fmTime = g.getFontMetrics(fontTime);
            FontMetrics fmName = g.getFontMetrics(fontName);
            FontMetrics fmDate = g.getFontMetrics(fontDate);

            int y = PAD_V;
            String prevDate = null;

            for (MessageResponse msg : messages) {
                // Date separator
                if (msg.getCreatedAt() != null) {
                    String date = msg.getCreatedAt().toLocalDate().toString();
                    if (!date.equals(prevDate)) {
                        String label = date;
                        int lw = fmDate.stringWidth(label) + 20;
                        int lh = fmDate.getHeight() + 6;
                        int lx = (W - lw) / 2;
                        g.setColor(new Color(30, 44, 58));
                        g.fill(new RoundRectangle2D.Float(lx, y, lw, lh, 10, 10));
                        g.setFont(fontDate);
                        g.setColor(TEXT_SEC);
                        g.drawString(label, lx + 10, y + lh - fmDate.getDescent() - 3);
                        y += lh + GAP;
                        prevDate = date;
                    }
                }

                boolean own = msg.getSender() != null && myLogin.equals(msg.getSender().getLogin());
                int maxBW = Math.min(MAX_BUBBLE_W, W - PAD_H * 2 - 20);
                int innerW = maxBW - BPAD_H * 2;

                // Считаем высоту пузырька
                int bh = BPAD_V;
                int nameH = 0;
                if (!own && msg.getSender() != null) { nameH = fmName.getHeight() + 2; bh += nameH; }
                String content = msg.getContent() != null ? msg.getContent() : "";
                int th = textHeight(fmMsg, content, innerW);
                bh += th + 2 + fmTime.getHeight() + BPAD_V;

                // Считаем ширину пузырька (не шире maxBW, но и не уже текста)
                int textW = measureTextWidth(fmMsg, content, innerW);
                int timeW = fmTime.stringWidth(msg.getCreatedAt() != null ? msg.getCreatedAt().format(TIME_FMT) : "");
                int nameW = (!own && msg.getSender() != null) ? fmName.stringWidth(msg.getSender().getLogin()) : 0;
                int contentW = Math.max(Math.max(textW, timeW), nameW);
                int bw = Math.min(maxBW, contentW + BPAD_H * 2 + 4);

                int bx = own ? W - PAD_H - bw : PAD_H;

                g.setColor(own ? BG_MSG_OUT : BG_MSG_IN);
                g.fill(new RoundRectangle2D.Float(bx, y, bw, bh, RADIUS, RADIUS));

                int cy = y + BPAD_V;

                if (!own && msg.getSender() != null) {
                    g.setFont(fontName);
                    g.setColor(ACCENT);
                    g.drawString(msg.getSender().getLogin(), bx + BPAD_H, cy + fmName.getAscent());
                    cy += nameH;
                }

                g.setFont(fontMsg);
                g.setColor(TEXT_PRIMARY);
                drawWrappedText(g, fmMsg, content, bx + BPAD_H, cy, innerW);
                cy += th + 2;

                g.setFont(fontTime);
                g.setColor(own ? new Color(160, 200, 240) : TEXT_SEC);
                String timeStr = msg.getCreatedAt() != null ? msg.getCreatedAt().format(TIME_FMT) : "";
                g.drawString(timeStr, bx + bw - BPAD_H - fmTime.stringWidth(timeStr), cy + fmTime.getAscent());

                y += bh + GAP;
            }

            g.dispose();
        }

        /** Ширина текста с учётом переноса */
        private int measureTextWidth(FontMetrics fm, String text, int maxW) {
            if (text.isEmpty()) return 0;
            int maxLine = 0, lineW = 0;
            for (String word : text.split(" ")) {
                int ww = fm.stringWidth(word + " ");
                if (lineW + ww > maxW && lineW > 0) { maxLine = Math.max(maxLine, lineW); lineW = ww; }
                else lineW += ww;
            }
            return Math.min(maxW, Math.max(maxLine, lineW));
        }

        /** Рисует текст с переносом слов */
        private void drawWrappedText(Graphics2D g, FontMetrics fm, String text, int x, int y, int maxW) {
            int lineH = fm.getHeight();
            int cy = y + fm.getAscent();
            String[] paragraphs = text.split("\n", -1);
            for (String para : paragraphs) {
                String[] words = para.split(" ");
                StringBuilder line = new StringBuilder();
                for (String word : words) {
                    String test = line.length() > 0 ? line + " " + word : word;
                    if (fm.stringWidth(test) > maxW && line.length() > 0) {
                        g.drawString(line.toString(), x, cy);
                        cy += lineH;
                        line = new StringBuilder(word);
                    } else {
                        line = new StringBuilder(test);
                    }
                }
                if (line.length() > 0) { g.drawString(line.toString(), x, cy); cy += lineH; }
            }
        }
    }
}
