package com.cumt.lanim.client.ui;

import com.cumt.lanim.util.UiTheme;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GridLayout;

/** 文件传输进度对话框，发送与接收共用。 */
public class FileProgressDialog extends JDialog {

    private final JLabel nameLabel = new JLabel();
    private final JLabel percentLabel = new JLabel("0%");
    private final JLabel stateLabel = new JLabel("准备中…");
    private final JLabel speedLabel = new JLabel(" ");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final UiTheme.FlatButton closeButton = UiTheme.ghostButton("关闭");

    public FileProgressDialog(Frame owner, String title, String fileName, String direction) {
        super(owner, title, false);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout());
        JPanel content = new JPanel();
        content.setBackground(java.awt.Color.WHITE);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 24, 16, 24));

        JLabel directionLabel = new JLabel(direction);
        directionLabel.setFont(UiTheme.FONT_SMALL);
        directionLabel.setForeground(UiTheme.MUTED);
        nameLabel.setText(fileName);
        nameLabel.setFont(UiTheme.FONT_H2);
        nameLabel.setForeground(UiTheme.TEXT);

        progress.setValue(0);
        progress.setStringPainted(false);
        progress.setPreferredSize(new Dimension(360, 12));
        progress.setBorderPainted(false);

        JPanel labels = new JPanel(new GridLayout(1, 2));
        labels.setOpaque(false);
        stateLabel.setFont(UiTheme.FONT_SMALL);
        stateLabel.setForeground(UiTheme.MUTED);
        percentLabel.setFont(UiTheme.FONT_BOLD);
        percentLabel.setForeground(UiTheme.PRIMARY);
        percentLabel.setHorizontalAlignment(JLabel.RIGHT);
        labels.add(stateLabel);
        labels.add(percentLabel);

        speedLabel.setFont(UiTheme.FONT_SMALL);
        speedLabel.setForeground(UiTheme.MUTED);
        speedLabel.setBorder(new EmptyBorder(6, 0, 0, 0));
        closeButton.setEnabled(false);
        closeButton.addActionListener(e -> dispose());

        JPanel buttonRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(closeButton);

        content.add(directionLabel);
        content.add(nameLabel);
        content.add(javax.swing.Box.createVerticalStrut(16));
        content.add(progress);
        content.add(javax.swing.Box.createVerticalStrut(6));
        content.add(labels);
        content.add(speedLabel);
        content.add(javax.swing.Box.createVerticalStrut(10));
        content.add(buttonRow);

        add(content, BorderLayout.CENTER);
        setSize(new Dimension(520, 260));
        setLocationRelativeTo(owner);
    }

    public void updateProgress(long sent, long total, double speedKb) {
        int value = total <= 0 ? 0 : (int) Math.min(100, sent * 100 / total);
        SwingUtilities.invokeLater(() -> {
            progress.setValue(value);
            percentLabel.setText(value + "%");
            stateLabel.setText("正在传输 " + format(sent) + " / " + format(total));
            speedLabel.setText(speedKb > 0
                    ? String.format("传输速度 %.1f KB/s", speedKb)
                    : "正在接收数据…");
        });
    }

    public void setState(String text) {
        SwingUtilities.invokeLater(() -> stateLabel.setText(text));
    }

    public void finish(boolean success, String message) {
        SwingUtilities.invokeLater(() -> {
            progress.setValue(100);
            percentLabel.setText(success ? "100%" : "失败");
            stateLabel.setText(message);
            stateLabel.setForeground(success ? UiTheme.SUCCESS : UiTheme.DANGER);
            speedLabel.setText(success ? "文件传输完成" : " ");
            closeButton.setEnabled(true);
        });
    }

    private String format(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
    }
}
