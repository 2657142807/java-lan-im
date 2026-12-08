package com.cumt.lanim.client.ui;

import com.cumt.lanim.client.ClientConfig;
import com.cumt.lanim.client.ImClient;
import com.cumt.lanim.common.LoginResult;
import com.cumt.lanim.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** 客户端登录与注册窗口。 */
public class LoginFrame extends JFrame {

    private final ClientConfig config;
    private ImClient client;

    private final JTextField ipField;
    private final JTextField portField;
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final JTextField regUserField = new JTextField();
    private final JPasswordField regPassField = new JPasswordField();
    private final JPasswordField regPass2Field = new JPasswordField();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel registerStatusLabel = new JLabel("提示：请先在“账号登录”页设置服务器地址。");
    private final UiTheme.FlatButton loginButton = UiTheme.primaryButton("登  录");
    private final UiTheme.FlatButton registerButton = UiTheme.primaryButton("注  册");
    private final JTabbedPane tabs = new JTabbedPane();

    public LoginFrame(ClientConfig config) {
        this.config = config;
        this.ipField = new JTextField(config.getServerIp());
        this.portField = new JTextField(String.valueOf(config.getPort()));

        setTitle("LAN-IM 局域网即时通信系统");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(480, 680);
        setLocationRelativeTo(null);
        setResizable(false);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BG);

        add(new BrandPanel(), BorderLayout.NORTH);
        add(buildCard(), BorderLayout.CENTER);

        loginButton.addActionListener(e -> doLogin());
        registerButton.addActionListener(e -> doRegister());
        passField.addActionListener(e -> doLogin());
        regPass2Field.addActionListener(e -> doRegister());
    }

    private JPanel buildCard() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(18, 30, 22, 30));

        JPanel card = UiTheme.card(16);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(10, 18, 16, 18));
        tabs.setFont(UiTheme.FONT_BOLD);
        tabs.setBackground(Color.WHITE);
        tabs.addTab("账号登录", buildLoginPanel());
        tabs.addTab("新用户注册", buildRegisterPanel());
        card.add(tabs, BorderLayout.CENTER);

        wrapper.add(card, BorderLayout.CENTER);
        JLabel footer = new JLabel("中国矿业大学  《Java语言及网络编程》课程设计", JLabel.CENTER);
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.MUTED);
        footer.setBorder(new EmptyBorder(10, 0, 0, 0));
        wrapper.add(footer, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(18, 6, 8, 6));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.gridx = 0;
        gbc.weightx = 1;

        gbc.gridy = 0;
        JLabel serverLabel = fieldLabel("服务器地址");
        panel.add(serverLabel, gbc);
        gbc.gridy = 1;
        JPanel serverRow = new JPanel(new BorderLayout(8, 0));
        serverRow.setOpaque(false);
        serverRow.add(ipField, BorderLayout.CENTER);
        portField.setPreferredSize(new Dimension(74, 30));
        serverRow.add(portField, BorderLayout.EAST);
        panel.add(serverRow, gbc);

        gbc.gridy = 2;
        panel.add(fieldLabel("用户名"), gbc);
        gbc.gridy = 3;
        panel.add(styleField(userField), gbc);
        gbc.gridy = 4;
        panel.add(fieldLabel("密码"), gbc);
        gbc.gridy = 5;
        panel.add(styleField(passField), gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(12, 4, 4, 4);
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.DANGER);
        panel.add(statusLabel, gbc);

        gbc.gridy = 7;
        gbc.insets = new Insets(10, 4, 4, 4);
        loginButton.setPreferredSize(new Dimension(0, 42));
        panel.add(loginButton, gbc);

        gbc.gridy = 8;
        gbc.weighty = 1;
        gbc.insets = new Insets(10, 4, 0, 4);
        JLabel hint = new JLabel("提示：首次使用请先注册账号，注册信息保存在服务端。");
        hint.setFont(UiTheme.FONT_SMALL);
        hint.setForeground(UiTheme.MUTED);
        panel.add(hint, gbc);
        return panel;
    }

    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(18, 6, 8, 6));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.gridx = 0;
        gbc.weightx = 1;

        gbc.gridy = 0;
        panel.add(fieldLabel("用户名（2~20位中文、字母或数字）"), gbc);
        gbc.gridy = 1;
        panel.add(styleField(regUserField), gbc);
        gbc.gridy = 2;
        panel.add(fieldLabel("密码（不少于6位）"), gbc);
        gbc.gridy = 3;
        panel.add(styleField(regPassField), gbc);
        gbc.gridy = 4;
        panel.add(fieldLabel("确认密码"), gbc);
        gbc.gridy = 5;
        panel.add(styleField(regPass2Field), gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(10, 4, 4, 4);
        registerStatusLabel.setFont(UiTheme.FONT_SMALL);
        registerStatusLabel.setForeground(UiTheme.MUTED);
        panel.add(registerStatusLabel, gbc);

        gbc.gridy = 7;
        gbc.insets = new Insets(12, 4, 4, 4);
        registerButton.setPreferredSize(new Dimension(0, 42));
        panel.add(registerButton, gbc);

        gbc.gridy = 8;
        gbc.weighty = 1;
        panel.add(Box.createVerticalGlue(), gbc);
        return panel;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    private JTextField styleField(JTextField field) {
        field.setPreferredSize(new Dimension(0, 34));
        field.setFont(UiTheme.FONT);
        field.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(4, 2, 4, 2)));
        return field;
    }

    private void doLogin() {
        String ip = ipField.getText().trim();
        String portText = portField.getText().trim();
        String name = userField.getText().trim();
        String password = new String(passField.getPassword());
        if (ip.isEmpty() || name.isEmpty() || password.isEmpty()) {
            showError("请填写服务器地址、用户名与密码");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            showError("端口号必须是数字");
            return;
        }
        loginButton.setEnabled(false);
        statusLabel.setForeground(UiTheme.MUTED);
        statusLabel.setText("正在连接服务器…");
        new SwingWorker<LoginResult, Void>() {
            @Override
            protected LoginResult doInBackground() {
                try {
                    if (client != null) {
                        client.close();
                    }
                    client = new ImClient();
                    client.connect(ip, port);
                    return client.login(name, password);
                } catch (Exception e) {
                    return new LoginResult(false, "连接失败：" + e.getMessage(), "");
                }
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                try {
                    LoginResult result = get();
                    if (result.isSuccess()) {
                        openMain(result.getUsername());
                    } else {
                        showError(result.getMessage());
                    }
                } catch (Exception e) {
                    showError("登录异常：" + e.getMessage());
                }
            }
        }.execute();
    }

    private void doRegister() {
        String ip = ipField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            showRegisterError("端口号必须是数字");
            return;
        }
        String name = regUserField.getText().trim();
        String password = new String(regPassField.getPassword());
        String confirm = new String(regPass2Field.getPassword());
        if (name.isEmpty() || password.isEmpty()) {
            showRegisterError("请填写用户名与密码");
            return;
        }
        if (password.length() < 6) {
            showRegisterError("密码长度不能少于 6 位");
            return;
        }
        if (!password.equals(confirm)) {
            showRegisterError("两次输入的密码不一致");
            return;
        }
        registerButton.setEnabled(false);
        registerStatusLabel.setForeground(UiTheme.MUTED);
        registerStatusLabel.setText("正在提交注册…");
        statusLabel.setForeground(UiTheme.MUTED);
        statusLabel.setText("正在提交注册…");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    if (client == null || !client.isConnected()) {
                        client = new ImClient();
                        client.connect(ip, port);
                    }
                    return client.register(name, password);
                } catch (Exception e) {
                    return "注册失败：" + e.getMessage();
                }
            }

            @Override
            protected void done() {
                registerButton.setEnabled(true);
                try {
                    String error = get();
                    if (error == null) {
                        statusLabel.setForeground(UiTheme.SUCCESS);
                        statusLabel.setText("注册成功，请使用新账号登录");
                        registerStatusLabel.setForeground(UiTheme.SUCCESS);
                        registerStatusLabel.setText("注册成功，请使用新账号登录");
                        userField.setText(name);
                        passField.setText("");
                        regUserField.setText("");
                        regPassField.setText("");
                        regPass2Field.setText("");
                        tabs.setSelectedIndex(0);
                        passField.requestFocusInWindow();
                    } else {
                        showRegisterError(error);
                    }
                } catch (Exception e) {
                    showRegisterError("注册异常：" + e.getMessage());
                }
            }
        }.execute();
    }

    private void showError(String message) {
        statusLabel.setForeground(UiTheme.DANGER);
        statusLabel.setText(message);
    }

    /** 注册页的错误同时显示在注册选项卡内，避免用户看不到反馈。 */
    private void showRegisterError(String message) {
        registerStatusLabel.setForeground(UiTheme.DANGER);
        registerStatusLabel.setText(message);
        statusLabel.setForeground(UiTheme.DANGER);
        statusLabel.setText(message);
    }

    private void openMain(String name) {
        MainFrame frame = new MainFrame(client, name);
        client.setListener(frame);
        frame.setVisible(true);
        dispose();
    }

    /** 顶部品牌区。 */
    private static class BrandPanel extends JPanel {
        BrandPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(0, 150));
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(30, 34, 18, 34));
            JLabel title = new JLabel("LAN-IM");
            title.setFont(new Font("Microsoft YaHei", Font.BOLD, 34));
            title.setForeground(Color.WHITE);
            JLabel subtitle = new JLabel("局域网即时通信与文件传输系统");
            subtitle.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
            subtitle.setForeground(new Color(0xDCE8FF));
            JLabel tag = new JLabel("TCP / 多线程 / Swing  ·  Java 17");
            tag.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
            tag.setForeground(new Color(0xB9CCF5));
            add(title);
            add(Box.createVerticalStrut(4));
            add(subtitle);
            add(Box.createVerticalStrut(6));
            add(tag);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x2F6BFF), getWidth(), getHeight(), new Color(0x6C4DFF)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(255, 255, 255, 22));
            g2.fillOval(getWidth() - 140, -60, 220, 220);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillOval(getWidth() - 60, 40, 120, 120);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
