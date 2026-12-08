package com.cumt.lanim.client.ui;

import com.cumt.lanim.client.FileReceiver;
import com.cumt.lanim.client.ImClient;
import com.cumt.lanim.client.LocalChatStore;
import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.common.FileOffer;
import com.cumt.lanim.common.FileResult;
import com.cumt.lanim.common.UserInfo;
import com.cumt.lanim.util.UiTheme;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 客户端主窗口：在线用户列表与群聊大厅。 */
public class MainFrame extends JFrame implements ImClient.Listener {

    private final ImClient client;
    private final String username;

    private final DefaultListModel<UserInfo> userModel = new DefaultListModel<>();
    private final JList<UserInfo> userList = new JList<>(userModel);
    private final JTextField searchField = new JTextField();
    private final JLabel onlineLabel = new JLabel("在线 0 人");
    private final JLabel statusLabel = new JLabel("已连接");
    private final ChatPane groupPane = new ChatPane();
    private final LocalChatStore store;
    private final JTextArea input = new JTextArea(3, 20);
    private final Map<String, ChatFrame> chatFrames = new HashMap<>();
    private final Map<String, FileReceiver> receivers = new ConcurrentHashMap<>();
    private final Map<String, FileProgressDialog> receiveDialogs = new ConcurrentHashMap<>();
    private final Map<String, FileOffer> fileOffers = new ConcurrentHashMap<>();
    private List<UserInfo> allUsers = new ArrayList<>();

    public MainFrame(ImClient client, String username) {
        this.client = client;
        this.username = username;
        this.store = new LocalChatStore(username);
        setTitle("LAN-IM 客户端  |  " + username);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1120, 760);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                client.close();
                dispose();
                System.exit(0);
            }
        });
        bindEnterToSend();
        groupPane.addSystem("欢迎使用 LAN-IM，群聊消息对所有在线用户可见。");
        List<ChatDeliver> groupHistory = store.groupHistory(50);
        if (!groupHistory.isEmpty()) {
            groupPane.addSystem("—— 以下是本地群聊记录 ——");
            for (ChatDeliver message : groupHistory) {
                groupPane.addHistoryMessage(message, message.getFrom().equals(username));
            }
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(12, 20, 12, 20)));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        JLabel brand = new JLabel("LAN-IM");
        brand.setFont(new Font("Microsoft YaHei", Font.BOLD, 22));
        brand.setForeground(UiTheme.PRIMARY);
        JLabel subtitle = new JLabel("局域网即时通信");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.MUTED);
        left.add(brand);
        left.add(Box.createHorizontalStrut(10));
        left.add(subtitle);
        left.add(Box.createHorizontalStrut(18));
        onlineLabel.setFont(UiTheme.FONT_SMALL);
        onlineLabel.setForeground(UiTheme.SUCCESS);
        left.add(onlineLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        UiTheme.FlatButton history = UiTheme.ghostButton("聊天记录");
        history.addActionListener(e -> new HistoryDialog(store, this, null).setVisible(true));
        right.add(history);
        right.add(new Avatar(username, 34));
        JLabel name = new JLabel(username);
        name.setFont(UiTheme.FONT_H2);
        name.setForeground(UiTheme.TEXT);
        right.add(name);
        UiTheme.FlatButton logout = UiTheme.ghostButton("退出登录");
        logout.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(this, "确定要退出登录吗？", "退出",
                    JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                client.close();
                dispose();
                System.exit(0);
            }
        });
        right.add(logout);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);

        JPanel sidebar = new JPanel(new BorderLayout(0, 10));
        sidebar.setBackground(Color.WHITE);
        sidebar.setPreferredSize(new Dimension(270, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER),
                new EmptyBorder(14, 12, 12, 12)));

        JPanel sideHeader = new JPanel();
        sideHeader.setOpaque(false);
        sideHeader.setLayout(new BoxLayout(sideHeader, BoxLayout.Y_AXIS));
        JLabel sideTitle = new JLabel("在线用户");
        sideTitle.setFont(UiTheme.FONT_H1);
        sideTitle.setForeground(UiTheme.TEXT);
        JLabel sideHint = new JLabel("双击用户开始私聊");
        sideHint.setFont(UiTheme.FONT_SMALL);
        sideHint.setForeground(UiTheme.MUTED);
        sideHeader.add(sideTitle);
        sideHeader.add(Box.createVerticalStrut(2));
        sideHeader.add(sideHint);
        sideHeader.add(Box.createVerticalStrut(10));

        searchField.setPreferredSize(new Dimension(0, 32));
        searchField.setFont(UiTheme.FONT);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                new EmptyBorder(4, 8, 4, 8)));
        searchField.putClientProperty("JTextField.placeholderText", "搜索用户");
        sideHeader.add(searchField);
        sidebar.add(sideHeader, BorderLayout.NORTH);

        userList.setCellRenderer(new UserRenderer());
        userList.setFixedCellHeight(56);
        userList.setBackground(Color.WHITE);
        userList.setBorder(new EmptyBorder(4, 0, 4, 0));
        userList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    UserInfo user = userList.getSelectedValue();
                    if (user != null) {
                        openChat(user.getUsername());
                    }
                }
            }
        });
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createEmptyBorder());
        userScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sidebar.add(userScroll, BorderLayout.CENTER);

        JLabel sideFooter = new JLabel("账号：" + username);
        sideFooter.setFont(UiTheme.FONT_SMALL);
        sideFooter.setForeground(UiTheme.MUTED);
        sidebar.add(sideFooter, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);

        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(Color.WHITE);
        chatHeader.setBorder(new EmptyBorder(12, 20, 12, 20));
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("群聊大厅");
        title.setFont(UiTheme.FONT_H1);
        title.setForeground(UiTheme.TEXT);
        JLabel desc = new JLabel("所有在线用户均可看到这里的消息");
        desc.setFont(UiTheme.FONT_SMALL);
        desc.setForeground(UiTheme.MUTED);
        titleBox.add(title);
        titleBox.add(desc);
        chatHeader.add(titleBox, BorderLayout.WEST);
        center.add(chatHeader, BorderLayout.NORTH);

        center.add(groupPane, BorderLayout.CENTER);
        center.add(buildInputPanel(), BorderLayout.SOUTH);

        body.add(sidebar, BorderLayout.WEST);
        body.add(center, BorderLayout.CENTER);
        return body;
    }

    private JPanel buildInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(10, 16, 10, 16)));

        input.setFont(UiTheme.FONT);
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setBorder(new EmptyBorder(6, 8, 6, 8));
        input.setBackground(new Color(0xF8FAFE));
        JScrollPane scroll = new JScrollPane(input);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.setPreferredSize(new Dimension(0, 74));
        panel.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        JLabel hint = new JLabel("Enter 发送，Shift + Enter 换行");
        hint.setFont(UiTheme.FONT_SMALL);
        hint.setForeground(UiTheme.MUTED);
        UiTheme.FlatButton send = UiTheme.primaryButton("发送");
        send.setPreferredSize(new Dimension(96, 34));
        send.addActionListener(e -> sendGroup());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(send);
        actions.add(hint, BorderLayout.WEST);
        actions.add(right, BorderLayout.EAST);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(0xEAEFF8));
        bar.setBorder(new EmptyBorder(5, 16, 5, 16));
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.MUTED);
        JLabel right = new JLabel("TCP 长连接 · 端口 " + client.getPort());
        right.setFont(UiTheme.FONT_SMALL);
        right.setForeground(UiTheme.MUTED);
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void bindEnterToSend() {
        input.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "send");
        input.getActionMap().put("send", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                sendGroup();
            }
        });
    }

    private void sendGroup() {
        String text = input.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            client.sendGroup(text);
            input.setText("");
            input.requestFocusInWindow();
        } catch (RuntimeException e) {
            statusLabel.setText("发送失败：" + e.getMessage());
            statusLabel.setForeground(UiTheme.DANGER);
        }
    }

    public ChatFrame openChat(String peer) {
        ChatFrame frame = chatFrames.get(peer);
        if (frame == null) {
            frame = new ChatFrame(client, this, username, peer, store);
            chatFrames.put(peer, frame);
        }
        frame.setVisible(true);
        frame.toFront();
        frame.requestFocusInput();
        return frame;
    }

    @Override
    public void onUserList(List<UserInfo> users) {
        allUsers = new ArrayList<>(users);
        applyFilter();
        onlineLabel.setText("在线 " + users.size() + " 人");
        for (ChatFrame frame : chatFrames.values()) {
            boolean online = users.stream().anyMatch(u -> u.getUsername().equals(frame.getPeer()));
            frame.setOnline(online);
        }
    }

    private void applyFilter() {
        String keyword = searchField.getText().trim().toLowerCase();
        userModel.clear();
        for (UserInfo user : allUsers) {
            if (keyword.isEmpty() || user.getUsername().toLowerCase().contains(keyword)) {
                userModel.addElement(user);
            }
        }
        if (userModel.isEmpty()) {
            statusLabel.setText(keyword.isEmpty() ? "暂无其他用户在线" : "未找到匹配的用户");
        }
    }

    @Override
    public void onChat(ChatDeliver message) {
        store.append(message);
        if (message.isGroup()) {
            groupPane.addMessage(message, message.getFrom().equals(username));
            return;
        }
        boolean self = message.getFrom().equals(username);
        String peer = self ? message.getTo() : message.getFrom();
        ChatFrame frame = chatFrames.get(peer);
        if (frame == null) {
            frame = new ChatFrame(client, this, username, peer, store);
            chatFrames.put(peer, frame);
        }
        frame.receive(message, self);
        if (!frame.isVisible()) {
            statusLabel.setForeground(UiTheme.PRIMARY);
            statusLabel.setText("收到来自 " + message.getFrom() + " 的新消息，双击用户可查看");
        }
    }

    @Override
    public void onFileOffer(FileOffer offer) {
        fileOffers.put(offer.getTransferId(), offer);
        ChatFrame chat = chatFrames.get(offer.getFrom());
        if (chat == null) {
            chat = new ChatFrame(client, this, username, offer.getFrom(), store);
            chatFrames.put(offer.getFrom(), chat);
        }
        chat.addSystem(offer.getFrom() + " 请求发送文件：" + offer.getFileName()
                + "（" + offer.getSizeText() + "）");
        boolean accepted = FileOfferDialog.ask(this, offer);
        if (!accepted) {
            client.acceptFile(offer.getTransferId(), false);
            openChat(offer.getFrom()).addSystem("已拒绝 " + offer.getFrom()
                    + " 发送的文件 " + offer.getFileName());
            return;
        }
        try {
            FileReceiver receiver = new FileReceiver(offer, "received");
            receivers.put(offer.getTransferId(), receiver);
            FileProgressDialog dialog = new FileProgressDialog(this, "接收文件",
                    offer.getFileName(), offer.getFrom() + " 发送给你");
            receiveDialogs.put(offer.getTransferId(), dialog);
            dialog.setVisible(true);
            client.acceptFile(offer.getTransferId(), true);
        } catch (Exception e) {
            client.acceptFile(offer.getTransferId(), false);
            JOptionPane.showMessageDialog(this, "无法创建接收文件：" + e.getMessage(), "错误",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void onFileChunk(String id, int seq, byte[] data) {
        FileReceiver receiver = receivers.get(id);
        if (receiver == null) {
            return;
        }
        try {
            receiver.append(data);
            FileProgressDialog dialog = receiveDialogs.get(id);
            if (dialog != null) {
                dialog.updateProgress(receiver.getReceived(), receiver.getTotal(), 0);
            }
        } catch (Exception e) {
            receivers.remove(id);
            client.sendFileResult(id, false, "写入接收文件失败：" + e.getMessage());
        }
    }

    @Override
    public void onFileComplete(String id) {
        FileOffer offer = fileOffers.remove(id);
        FileReceiver receiver = receivers.remove(id);
        if (receiver == null) {
            return;
        }
        try {
            java.io.File file = receiver.finish();
            client.sendFileResult(id, true, "文件接收成功");
            FileProgressDialog dialog = receiveDialogs.remove(id);
            if (dialog != null) {
                dialog.finish(true, "接收完成，已保存为 " + file.getName());
            }
            if (offer != null) {
                SwingUtilities.invokeLater(() -> openChat(offer.getFrom()).addReceivedFile(offer, file));
            } else {
                SwingUtilities.invokeLater(() -> groupPane.addSystem(
                        "文件已保存到 " + Paths.get(file.getAbsolutePath())));
            }
        } catch (Exception e) {
            client.sendFileResult(id, false, e.getMessage());
            FileProgressDialog dialog = receiveDialogs.remove(id);
            if (dialog != null) {
                dialog.finish(false, e.getMessage());
            }
            if (offer != null) {
                SwingUtilities.invokeLater(() -> openChat(offer.getFrom())
                        .addSystem("文件接收失败：" + e.getMessage()));
            }
        }
    }

    @Override
    public void onFileResult(String id, FileResult result) {
        // 发送方的进度对话框由 FileSender 回调处理，此处无需额外处理
    }

    @Override
    public void onNotice(String text, int level) {
        groupPane.addSystem(text);
        statusLabel.setText(text);
        statusLabel.setForeground(level == 2 ? UiTheme.DANGER : level == 1 ? UiTheme.WARNING : UiTheme.MUTED);
    }

    @Override
    public void onDisconnected(String reason) {
        statusLabel.setText(reason);
        statusLabel.setForeground(UiTheme.DANGER);
        input.setEnabled(false);
        JOptionPane.showMessageDialog(this, reason, "连接断开", JOptionPane.WARNING_MESSAGE);
    }

    public ImClient getClient() {
        return client;
    }

    public String getUsername() {
        return username;
    }

    /** 用户列表单元格：头像 + 用户名 + IP。 */
    private static class UserRenderer implements ListCellRenderer<UserInfo> {
        @Override
        public Component getListCellRendererComponent(JList<? extends UserInfo> list, UserInfo value, int index,
                                                      boolean selected, boolean focus) {
            JPanel panel = new JPanel(new BorderLayout(10, 0));
            panel.setBorder(new EmptyBorder(6, 8, 6, 8));
            panel.setOpaque(true);
            panel.setBackground(selected ? new Color(0xE8F0FF) : Color.WHITE);
            panel.add(new Avatar(value.getUsername(), 36), BorderLayout.WEST);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel nameLabel = new JLabel(value.getUsername());
            nameLabel.setFont(UiTheme.FONT_BOLD);
            nameLabel.setForeground(UiTheme.TEXT);
            JLabel ipLabel = new JLabel(value.getIp() + " · " + value.getLoginTimeText() + " 上线");
            ipLabel.setFont(UiTheme.FONT_SMALL);
            ipLabel.setForeground(UiTheme.MUTED);
            text.add(nameLabel);
            text.add(ipLabel);
            panel.add(text, BorderLayout.CENTER);
            return panel;
        }
    }
}
