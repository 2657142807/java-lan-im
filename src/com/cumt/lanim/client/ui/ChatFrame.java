package com.cumt.lanim.client.ui;

import com.cumt.lanim.client.FileSender;
import com.cumt.lanim.client.ImClient;
import com.cumt.lanim.client.LocalChatStore;
import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.common.FileOffer;
import com.cumt.lanim.util.UiTheme;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.List;

/** 私聊窗口。 */
public class ChatFrame extends JFrame {

    private final ImClient client;
    private final MainFrame owner;
    private final String self;
    private final String peer;
    private final LocalChatStore store;
    private final boolean selfChat;
    private int unread;

    private final ChatPane pane = new ChatPane();
    private final JTextArea input = new JTextArea(3, 20);
    private final JLabel stateLabel = new JLabel("在线");
    private final UiTheme.FlatButton sendButton = UiTheme.primaryButton("发送");

    public ChatFrame(ImClient client, MainFrame owner, String self, String peer, LocalChatStore store) {
        this.client = client;
        this.owner = owner;
        this.self = self;
        this.peer = peer;
        this.store = store;
        this.selfChat = self.equals(peer);
        updateTitle();
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setSize(640, 620);
        setMinimumSize(new Dimension(480, 480));
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        add(buildHeader(), BorderLayout.NORTH);
        add(pane, BorderLayout.CENTER);
        add(buildInput(), BorderLayout.SOUTH);

        pane.addSystem(selfChat
                ? "这里是与自己的对话，消息只保存在本机，可用来记笔记或传文件。"
                : "你正在与 " + peer + " 私聊，消息仅双方可见。");
        List<ChatDeliver> history = store.privateHistory(peer, 50);
        if (!history.isEmpty()) {
            pane.addSystem("—— 以下是本地聊天记录 ——");
            for (ChatDeliver message : history) {
                pane.addHistoryMessage(message, message.getFrom().equals(self));
            }
        }
        bindEnterToSend();
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                unread = 0;
                updateTitle();
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                // 关闭后由主窗口保留聊天记录，再次双击可重新打开
            }
        });
    }

    private void updateTitle() {
        String base = selfChat ? "我的收藏（仅自己可见）  -  LAN-IM"
                : "与 " + peer + " 聊天  -  LAN-IM";
        setTitle(unread > 0 ? base + "（" + unread + " 条未读）" : base);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(12, 16, 12, 16)));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(new Avatar(peer, 40));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(selfChat ? "我的收藏" : peer);
        name.setFont(UiTheme.FONT_H1);
        name.setForeground(UiTheme.TEXT);
        stateLabel.setText(selfChat ? "仅自己可见" : "在线");
        stateLabel.setFont(UiTheme.FONT_SMALL);
        stateLabel.setForeground(selfChat ? UiTheme.MUTED : UiTheme.SUCCESS);
        text.add(name);
        text.add(stateLabel);
        left.add(text);

        UiTheme.FlatButton historyButton = UiTheme.ghostButton("聊天记录");
        historyButton.addActionListener(e -> new HistoryDialog(store, owner, peer).setVisible(true));
        UiTheme.FlatButton fileButton = UiTheme.ghostButton("发送文件");
        fileButton.addActionListener(e -> chooseFile());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        right.setOpaque(false);
        right.add(historyButton);
        right.add(fileButton);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildInput() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(10, 14, 10, 14)));
        input.setFont(UiTheme.FONT);
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setBorder(new EmptyBorder(6, 8, 6, 8));
        input.setBackground(new Color(0xF8FAFE));
        JScrollPane scroll = new JScrollPane(input);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.setPreferredSize(new Dimension(0, 72));
        panel.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        JLabel hint = new JLabel("Enter 发送，Shift + Enter 换行");
        hint.setFont(UiTheme.FONT_SMALL);
        hint.setForeground(UiTheme.MUTED);
        sendButton.setPreferredSize(new Dimension(96, 34));
        sendButton.addActionListener(e -> send());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(sendButton);
        actions.add(hint, BorderLayout.WEST);
        actions.add(right, BorderLayout.EAST);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void bindEnterToSend() {
        input.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "send");
        input.getActionMap().put("send", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                send();
            }
        });
    }

    private void send() {
        String text = input.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            client.sendPrivate(peer, text);
            input.setText("");
            input.requestFocusInWindow();
        } catch (RuntimeException e) {
            pane.addSystem("发送失败：" + e.getMessage());
        }
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择要发送给 " + peer + " 的文件");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (file == null || !file.isFile()) {
            return;
        }
        if (file.length() > 512L * 1024 * 1024) {
            pane.addSystem("文件超过 512 MB，无法发送。");
            return;
        }
        FileProgressDialog dialog = new FileProgressDialog(this, "发送文件", file.getName(), "发送给 " + peer);
        dialog.setVisible(true);
        pane.addSystem("开始向 " + peer + " 发送文件：" + file.getName());
        FileSender sender = new FileSender(client, peer, file, new FileSender.Callback() {
            @Override
            public void onState(String text) {
                dialog.setState(text);
            }

            @Override
            public void onProgress(long sent, long total, double speedKb) {
                dialog.updateProgress(sent, total, speedKb);
            }

            @Override
            public void onFinished(boolean success, String message) {
                dialog.finish(success, message);
                SwingUtilities.invokeLater(() -> addSentFile(file, success, message));
            }
        });
        Thread thread = new Thread(sender, "file-sender");
        thread.setDaemon(true);
        thread.start();
    }

    public void receive(ChatDeliver message, boolean selfMessage) {
        pane.addMessage(message, selfMessage);
        if (!selfMessage && (!isActive() || !isVisible())) {
            unread++;
            updateTitle();
        }
    }

    /** 接收完成后在私聊窗口追加文件卡片和保存位置。 */
    public void addReceivedFile(FileOffer offer, File file) {
        String folderName = file.getParentFile() == null ? "received" : file.getParentFile().getName();
        pane.addFileCard(offer.getFrom(), file.getName(), offer.getSizeText(),
                "已接收，保存在 " + folderName + " 文件夹", file.getParentFile(), false);
    }

    /** 发送结束后在私聊窗口追加文件卡片。 */
    public void addSentFile(File file, boolean success, String message) {
        String status = success ? "发送成功" : "发送失败：" + message;
        pane.addFileCard("我", file.getName(), formatSize(file.length()), status, null, true);
    }

    public void addSystem(String text) {
        pane.addSystem(text);
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
    }

    public void setOnline(boolean online) {
        if (selfChat) {
            return;
        }
        stateLabel.setText(online ? "在线" : "离线");
        stateLabel.setForeground(online ? UiTheme.SUCCESS : UiTheme.MUTED);
        sendButton.setEnabled(online);
    }

    public void requestFocusInput() {
        SwingUtilities.invokeLater(input::requestFocusInWindow);
    }

    public String getPeer() {
        return peer;
    }
}
