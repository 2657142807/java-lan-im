package com.cumt.lanim.client.ui;

import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

/** 聊天消息面板：按发送方左右对齐显示气泡，系统消息居中显示。 */
public class ChatPane extends JPanel {

    private static final int MAX_BUBBLE_WIDTH = 380;

    private final JPanel list = new JPanel();
    private final JScrollPane scroll;

    public ChatPane() {
        setLayout(new BorderLayout());
        setBackground(new Color(0xF7F9FD));
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(new Color(0xF7F9FD));
        list.setBorder(new EmptyBorder(12, 14, 12, 14));
        scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(new Color(0xF7F9FD));
        add(scroll, BorderLayout.CENTER);
    }

    /** 追加一条聊天消息。 */
    public void addMessage(ChatDeliver message, boolean self) {
        addBubble(message.getFrom(), message.getContent(), message.getTimeText(), self, message.isOffline());
    }

    /** 追加一条来自本地历史记录的消息，时间使用消息原始时间。 */
    public void addHistoryMessage(ChatDeliver message, boolean self) {
        addBubble(message.getFrom(), message.getContent(),
                new SimpleDateFormat("MM-dd HH:mm").format(new Date(message.getTime())),
                self, message.isOffline());
    }

    /** 追加一条聊天消息。 */
    public void addBubble(String from, String content, String time, boolean self, boolean offline) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 0, 4, 0));

        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        JLabel meta = new JLabel((self ? "我" : from) + "  " + time + (offline ? "  · 离线消息" : ""));
        meta.setFont(UiTheme.FONT_SMALL);
        meta.setForeground(UiTheme.MUTED);
        meta.setAlignmentX(self ? 1.0f : 0.0f);

        JPanel bubble = new UiTheme.RoundedPanel(12, self ? UiTheme.BUBBLE_SELF : UiTheme.BUBBLE_OTHER);
        bubble.setLayout(new BorderLayout());
        bubble.setBorder(new EmptyBorder(8, 12, 8, 12));

        JTextArea text = new JTextArea(content);
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(UiTheme.FONT);
        text.setForeground(UiTheme.TEXT);
        text.setBorder(null);
        text.setSize(new Dimension(bubbleWidth(content, text), Short.MAX_VALUE));
        Dimension pref = text.getPreferredSize();
        text.setPreferredSize(new Dimension(pref.width + 2, pref.height + 2));
        bubble.add(text, BorderLayout.CENTER);

        JPanel bubbleRow = new JPanel(new BorderLayout());
        bubbleRow.setOpaque(false);
        if (self) {
            bubbleRow.add(bubble, BorderLayout.EAST);
            column.setAlignmentX(1.0f);
        } else {
            bubbleRow.add(bubble, BorderLayout.WEST);
        }
        bubbleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, pref.height + 26));

        column.add(meta);
        column.add(Box.createVerticalStrut(3));
        column.add(bubbleRow);
        row.add(column, self ? BorderLayout.EAST : BorderLayout.WEST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, pref.height + 40));

        list.add(row);
        list.add(Box.createVerticalStrut(2));
        list.revalidate();
        scrollToBottom();
    }

    /** 追加一张文件消息卡片，包含文件名、大小、状态和可选的“打开文件夹”按钮。 */
    public void addFileCard(String owner, String fileName, String sizeText, String status, File folder, boolean self) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 0, 4, 0));

        JLabel meta = new JLabel((self ? "我" : owner) + "  " + new SimpleDateFormat("HH:mm").format(new Date()));
        meta.setFont(UiTheme.FONT_SMALL);
        meta.setForeground(UiTheme.MUTED);
        meta.setAlignmentX(self ? 1.0f : 0.0f);

        JPanel card = new UiTheme.RoundedPanel(12, self ? UiTheme.BUBBLE_SELF : Color.WHITE);
        card.setLayout(new BorderLayout(10, 0));
        card.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel icon = new UiTheme.RoundedPanel(8, UiTheme.PRIMARY);
        icon.setPreferredSize(new Dimension(44, 44));
        icon.setLayout(new BorderLayout());
        JLabel iconText = new JLabel("文件", JLabel.CENTER);
        iconText.setForeground(Color.WHITE);
        iconText.setFont(new Font("Microsoft YaHei", Font.BOLD, 11));
        icon.add(iconText, BorderLayout.CENTER);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("<html><div style='width:220px'><b>" + escapeHtml(fileName) + "</b></div></html>");
        name.setFont(UiTheme.FONT_BOLD);
        name.setForeground(UiTheme.TEXT);
        JLabel info = new JLabel("<html><div style='width:220px'>"
                + escapeHtml(sizeText + " · " + status) + "</div></html>");
        info.setFont(UiTheme.FONT_SMALL);
        info.setForeground(UiTheme.MUTED);
        text.add(name);
        text.add(Box.createVerticalStrut(2));
        text.add(info);
        if (folder != null) {
            UiTheme.FlatButton open = UiTheme.ghostButton("打开文件夹");
            open.setFont(UiTheme.FONT_SMALL);
            open.setBorder(new EmptyBorder(3, 8, 3, 8));
            open.addActionListener(e -> {
                try {
                    Desktop.getDesktop().open(folder);
                } catch (Exception ignored) {
                    // 无法打开资源管理器时忽略
                }
            });
            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
            btnRow.setOpaque(false);
            btnRow.add(open);
            text.add(btnRow);
        }
        card.add(icon, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);

        JPanel bubbleRow = new JPanel(new BorderLayout());
        bubbleRow.setOpaque(false);
        if (self) {
            bubbleRow.add(card, BorderLayout.EAST);
        } else {
            bubbleRow.add(card, BorderLayout.WEST);
        }
        JPanel columnBox = new JPanel();
        columnBox.setOpaque(false);
        columnBox.setLayout(new BoxLayout(columnBox, BoxLayout.Y_AXIS));
        columnBox.add(meta);
        columnBox.add(Box.createVerticalStrut(3));
        columnBox.add(bubbleRow);
        row.add(columnBox, self ? BorderLayout.EAST : BorderLayout.WEST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, folder == null ? 110 : 150));

        list.add(row);
        list.add(Box.createVerticalStrut(2));
        list.revalidate();
        scrollToBottom();
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** 追加一条居中显示的系统提示。 */
    public void addSystem(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.MUTED);
        label.setHorizontalAlignment(JLabel.CENTER);
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(6, 10, 6, 10));
        row.add(label, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        list.add(row);
        list.add(Box.createVerticalStrut(2));
        list.revalidate();
        scrollToBottom();
    }

    private int bubbleWidth(String content, JTextArea text) {
        FontMetrics metrics = text.getFontMetrics(text.getFont());
        String longest = "";
        for (String line : content.split("\n")) {
            if (metrics.stringWidth(line) > metrics.stringWidth(longest)) {
                longest = line;
            }
        }
        return Math.max(48, Math.min(MAX_BUBBLE_WIDTH, metrics.stringWidth(longest) + 8));
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    public void clear() {
        list.removeAll();
        list.revalidate();
        list.repaint();
    }
}
