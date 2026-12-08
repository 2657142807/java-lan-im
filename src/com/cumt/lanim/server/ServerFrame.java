package com.cumt.lanim.server;

import com.cumt.lanim.common.UserInfo;
import com.cumt.lanim.util.Log;
import com.cumt.lanim.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 服务端图形控制台，显示运行状态、在线用户与实时日志。 */
public class ServerFrame extends JFrame {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ImServer server;
    private final JLabel statusLabel = new JLabel("● 运行中");
    private final JLabel listenLabel = new JLabel();
    private final JLabel onlineLabel = new JLabel("0");
    private final JLabel userCountLabel = new JLabel("0");
    private final JLabel transferLabel = new JLabel("0");
    private final DefaultListModel<String> userModel = new DefaultListModel<>();
    private final JTextArea logArea = new JTextArea();
    private JList<String> userList;

    public ServerFrame(ImServer server) {
        this.server = server;
        setTitle("LAN-IM 服务端控制台  |  " + server.getConfig().getBindIp() + ":" + server.getConfig().getPort());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(980, 680);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                server.stop();
                dispose();
                System.exit(0);
            }
        });

        Log.addListener(line -> SwingUtilities.invokeLater(() -> {
            logArea.append(line + "\n");
            int lines = logArea.getLineCount();
            if (lines > 600) {
                try {
                    logArea.replaceRange("", 0, logArea.getLineStartOffset(lines - 500));
                } catch (Exception ignored) {
                    // 忽略截断异常
                }
            }
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }));
        refreshUsers();
        startRefreshTimer();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(16, 22, 16, 22));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("LAN-IM 服务端控制台");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        JLabel subtitle = new JLabel("局域网即时通信与文件传输系统  ·  Java 17");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.MUTED);
        left.add(title);
        left.add(subtitle);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 6));
        right.setOpaque(false);
        statusLabel.setFont(UiTheme.FONT_BOLD);
        statusLabel.setForeground(UiTheme.SUCCESS);
        listenLabel.setText("监听 " + server.getListenText());
        listenLabel.setFont(UiTheme.FONT_SMALL);
        listenLabel.setForeground(UiTheme.MUTED);
        right.add(listenLabel);
        right.add(statusLabel);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(16, 22, 16, 22)));
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(UiTheme.BG);
        body.setBorder(new EmptyBorder(14, 18, 16, 18));

        JPanel stats = new JPanel(new java.awt.GridLayout(1, 3, 12, 0));
        stats.setOpaque(false);
        stats.add(statCard("在线用户", onlineLabel, UiTheme.PRIMARY));
        stats.add(statCard("注册用户", userCountLabel, UiTheme.SUCCESS));
        stats.add(statCard("进行中的文件传输", transferLabel, UiTheme.WARNING));
        body.add(stats, BorderLayout.NORTH);

        userModel.add(0, "（暂无在线用户）");
        userList = new JList<>(userModel);
        userList.setFont(UiTheme.FONT);
        userList.setFixedCellHeight(34);
        userList.setCellRenderer(new UserRenderer());
        userList.setBackground(Color.WHITE);
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createEmptyBorder());
        JPanel userCard = UiTheme.card(14);
        userCard.setLayout(new BorderLayout(0, 10));

        JPanel userHeader = new JPanel(new BorderLayout());
        userHeader.setOpaque(false);
        JLabel userTitle = new JLabel("在线用户");
        userTitle.setFont(UiTheme.FONT_H2);
        UiTheme.FlatButton broadcast = UiTheme.ghostButton("广播公告");
        broadcast.setFont(UiTheme.FONT_SMALL);
        broadcast.setBorder(new EmptyBorder(4, 8, 4, 8));
        broadcast.addActionListener(e -> doBroadcast());
        UiTheme.FlatButton kick = UiTheme.ghostButton("踢下线");
        kick.setFont(UiTheme.FONT_SMALL);
        kick.setBorder(new EmptyBorder(4, 8, 4, 8));
        kick.addActionListener(e -> doKick());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(broadcast);
        actions.add(kick);
        userHeader.add(userTitle, BorderLayout.WEST);
        userHeader.add(actions, BorderLayout.EAST);

        userCard.add(userHeader, BorderLayout.NORTH);
        userCard.add(userScroll, BorderLayout.CENTER);
        userCard.setPreferredSize(new Dimension(300, 0));

        logArea.setEditable(false);
        logArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        logArea.setBackground(new Color(0x0F172A));
        logArea.setForeground(new Color(0xD6E4FF));
        logArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createEmptyBorder());
        JPanel logCard = UiTheme.card(14);
        logCard.setLayout(new BorderLayout(0, 10));
        JLabel logTitle = new JLabel("运行日志   " + LocalDateTime.now().format(TIME));
        logTitle.setFont(UiTheme.FONT_H2);
        logCard.add(logTitle, BorderLayout.NORTH);
        logCard.add(logScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, userCard, logCard);
        split.setBorder(null);
        split.setDividerSize(12);
        split.setOpaque(false);
        split.setResizeWeight(0.26);
        body.add(split, BorderLayout.CENTER);
        return body;
    }

    private JPanel statCard(String title, JLabel value, Color color) {
        JPanel card = UiTheme.card(14);
        card.setLayout(new BorderLayout());
        JLabel name = new JLabel(title);
        name.setFont(UiTheme.FONT_SMALL);
        name.setForeground(UiTheme.MUTED);
        value.setFont(new Font("Microsoft YaHei", Font.BOLD, 26));
        value.setForeground(color);
        card.add(name, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private void startRefreshTimer() {
        new javax.swing.Timer(1000, e -> refreshUsers()).start();
    }

    private void refreshUsers() {
        String selected = userList == null || userList.getSelectedValue() == null
                ? null : userList.getSelectedValue();
        userModel.clear();
        java.util.List<UserInfo> users = server.sessions().snapshot();
        if (users.isEmpty()) {
            userModel.addElement("（暂无在线用户）");
        } else {
            for (UserInfo user : users) {
                userModel.addElement(user.getUsername() + "|" + user.getIp() + "|" + user.getLoginTimeText());
            }
        }
        if (selected != null) {
            for (int i = 0; i < userModel.size(); i++) {
                if (userModel.get(i).startsWith(selected.split("\\|")[0] + "|")) {
                    userList.setSelectedIndex(i);
                    break;
                }
            }
        }
        onlineLabel.setText(String.valueOf(users.size()));
        userCountLabel.setText(String.valueOf(server.users().size()));
        transferLabel.setText(String.valueOf(server.files().size()));
    }

    private void doBroadcast() {
        String text = JOptionPane.showInputDialog(this, "请输入公告内容：", "广播公告",
                JOptionPane.QUESTION_MESSAGE);
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        server.broadcastNotice(text);
    }

    private void doKick() {
        if (userList == null || userList.getSelectedValue() == null
                || userList.getSelectedValue().startsWith("（")) {
            JOptionPane.showMessageDialog(this, "请先在左侧选择一个在线用户。", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String username = userList.getSelectedValue().split("\\|")[0];
        int choice = JOptionPane.showConfirmDialog(this, "确定将 " + username + " 强制下线吗？",
                "踢下线", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            server.kick(username, "您已被管理员强制下线");
        }
    }

    private static class UserRenderer extends JLabel implements ListCellRenderer<String> {
        UserRenderer() {
            setOpaque(true);
            setBorder(new EmptyBorder(4, 8, 4, 8));
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value, int index,
                                                      boolean selected, boolean focus) {
            if (value.startsWith("（")) {
                setText(value);
                setFont(UiTheme.FONT_SMALL);
                setForeground(UiTheme.MUTED);
            } else {
                String[] parts = value.split("\\|");
                setText("<html><b>" + parts[0] + "</b><br><font color='#6B7280' size='2'>"
                        + (parts.length > 1 ? parts[1] : "") + " · " + (parts.length > 2 ? parts[2] : "") + " 上线</font></html>");
                setFont(UiTheme.FONT);
                setForeground(UiTheme.TEXT);
            }
            setBackground(selected ? new Color(0xE8F0FF) : Color.WHITE);
            return this;
        }
    }
}
