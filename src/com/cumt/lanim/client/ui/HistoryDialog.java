package com.cumt.lanim.client.ui;

import com.cumt.lanim.client.LocalChatStore;
import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** 本地聊天记录窗口：按会话查看、关键词搜索、导出。 */
public class HistoryDialog extends JDialog {

    private final LocalChatStore store;
    private final MainFrame owner;
    private final DefaultListModel<ConvEntry> convModel = new DefaultListModel<>();
    private final JList<ConvEntry> convList = new JList<>(convModel);
    private final JTextArea display = new JTextArea();
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> scopeBox = new JComboBox<>(new String[]{"全部", "私聊", "群聊"});
    private final JLabel statusLabel = new JLabel(" ");

    public HistoryDialog(LocalChatStore store, MainFrame owner, String initialPeer) {
        super(owner, "聊天记录  -  LAN-IM", false);
        this.store = store;
        this.owner = owner;
        setSize(960, 640);
        setMinimumSize(new Dimension(780, 520));
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        add(buildLeft(), BorderLayout.WEST);
        add(buildRight(), BorderLayout.CENTER);
        loadConversations();
        selectInitial(initialPeer);
        convList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelected();
                }
            }
        });
        convList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });
        // 初始选中项是在监听器注册前设置的，这里主动刷新一次内容
        showSelected();
    }

    private JPanel buildLeft() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setPreferredSize(new Dimension(270, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER),
                new EmptyBorder(12, 12, 12, 12)));
        JLabel title = new JLabel("会话");
        title.setFont(UiTheme.FONT_H1);
        title.setForeground(UiTheme.TEXT);
        panel.add(title, BorderLayout.NORTH);

        convList.setCellRenderer(new ConvRenderer());
        convList.setFixedCellHeight(56);
        convList.setBackground(Color.WHITE);
        convList.setBorder(new EmptyBorder(4, 0, 4, 0));
        JScrollPane scroll = new JScrollPane(convList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        panel.add(scroll, BorderLayout.CENTER);

        JLabel tip = new JLabel("双击会话可打开聊天窗口");
        tip.setFont(UiTheme.FONT_SMALL);
        tip.setForeground(UiTheme.MUTED);
        panel.add(tip, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildRight() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        searchField.setPreferredSize(new Dimension(240, 30));
        searchField.setFont(UiTheme.FONT);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), new EmptyBorder(4, 8, 4, 8)));
        scopeBox.setFont(UiTheme.FONT);

        UiTheme.FlatButton searchButton = UiTheme.primaryButton("搜索");
        searchButton.setFont(UiTheme.FONT_SMALL);
        searchButton.setBorder(new EmptyBorder(6, 14, 6, 14));
        searchButton.addActionListener(e -> doSearch());

        UiTheme.FlatButton resetButton = UiTheme.ghostButton("重置");
        resetButton.setFont(UiTheme.FONT_SMALL);
        resetButton.addActionListener(e -> {
            searchField.setText("");
            showSelected();
        });

        UiTheme.FlatButton exportButton = UiTheme.ghostButton("导出 txt");
        exportButton.setFont(UiTheme.FONT_SMALL);
        exportButton.addActionListener(e -> exportText());

        toolbar.add(new JLabel("关键词"));
        toolbar.add(searchField);
        toolbar.add(scopeBox);
        toolbar.add(searchButton);
        toolbar.add(resetButton);
        toolbar.add(Box.createHorizontalStrut(6));
        toolbar.add(exportButton);

        display.setEditable(false);
        display.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        display.setForeground(UiTheme.TEXT);
        display.setLineWrap(true);
        display.setWrapStyleWord(true);
        display.setBorder(new EmptyBorder(10, 12, 10, 12));
        display.setBackground(new Color(0xF7F9FD));
        JScrollPane scroll = new JScrollPane(display);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.MUTED);
        UiTheme.FlatButton openButton = UiTheme.primaryButton("打开会话");
        openButton.setFont(UiTheme.FONT_SMALL);
        openButton.addActionListener(e -> openSelected());
        UiTheme.FlatButton closeButton = UiTheme.ghostButton("关闭");
        closeButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(openButton);
        buttons.add(closeButton);
        bottom.add(statusLabel, BorderLayout.WEST);
        bottom.add(buttons, BorderLayout.EAST);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        searchField.addActionListener(e -> doSearch());
        return panel;
    }

    private void loadConversations() {
        convModel.clear();
        List<ChatDeliver> group = store.groupHistory(1);
        convModel.addElement(new ConvEntry("群聊大厅", "", true,
                group.isEmpty() ? null : group.get(group.size() - 1)));
        for (LocalChatStore.Conversation c : store.conversations()) {
            String label = c.getPeer().equals(store.getUsername()) ? "我的收藏" : c.getPeer();
            convModel.addElement(new ConvEntry(label, c.getPeer(), false, c.getLast()));
        }
        convList.setSelectedIndex(0);
    }

    private void selectInitial(String peer) {
        for (int i = 0; i < convModel.size(); i++) {
            ConvEntry entry = convModel.get(i);
            if (!entry.group && entry.peer.equals(peer)) {
                convList.setSelectedIndex(i);
                return;
            }
        }
    }

    private void showSelected() {
        ConvEntry entry = convList.getSelectedValue();
        if (entry == null) {
            return;
        }
        List<ChatDeliver> list = entry.group ? store.groupHistory(200) : store.privateHistory(entry.peer, 200);
        show(list, entry.group ? "群聊大厅" : "与 " + entry.peer + " 的私聊");
    }

    private void show(List<ChatDeliver> list, String title) {
        StringBuilder sb = new StringBuilder();
        sb.append(title).append("（共 ").append(list.size()).append(" 条）\n");
        sb.append("────────────────────────────────────────\n");
        if (list.isEmpty()) {
            sb.append("暂无聊天记录。\n");
        }
        for (ChatDeliver m : list) {
            sb.append('[').append(LocalChatStore.formatTime(m.getTime())).append("] ");
            sb.append(m.getFrom()).append("：");
            sb.append(m.getContent().replace("\n", " ↵ ")).append('\n');
        }
        display.setText(sb.toString());
        display.setCaretPosition(0);
        statusLabel.setText("显示 " + list.size() + " 条");
    }

    private void doSearch() {
        String keyword = searchField.getText().trim();
        if (keyword.isEmpty()) {
            showSelected();
            return;
        }
        int scope = scopeBox.getSelectedIndex();
        List<ChatDeliver> list = store.search(keyword, scope, 300);
        show(list, "搜索“" + keyword + "”");
        statusLabel.setText("找到 " + list.size() + " 条记录");
    }

    private void openSelected() {
        ConvEntry entry = convList.getSelectedValue();
        if (entry == null) {
            return;
        }
        if (entry.group) {
            dispose();
            return;
        }
        dispose();
        owner.openChat(entry.peer);
    }

    private void exportText() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出聊天记录");
        chooser.setSelectedFile(new File("聊天记录.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.write(chooser.getSelectedFile().toPath(),
                    display.getText().getBytes(StandardCharsets.UTF_8));
            statusLabel.setText("已导出：" + chooser.getSelectedFile().getAbsolutePath());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "导出失败：" + e.getMessage(), "错误",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class ConvEntry {
        final String label;
        final String peer;
        final boolean group;
        final ChatDeliver last;

        ConvEntry(String label, String peer, boolean group, ChatDeliver last) {
            this.label = label;
            this.peer = peer;
            this.group = group;
            this.last = last;
        }
    }

    private static class ConvRenderer extends JPanel implements ListCellRenderer<ConvEntry> {
        private final JLabel name = new JLabel();
        private final JLabel preview = new JLabel();

        ConvRenderer() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(6, 8, 6, 8));
            setOpaque(true);
            name.setFont(UiTheme.FONT_BOLD);
            name.setForeground(UiTheme.TEXT);
            preview.setFont(UiTheme.FONT_SMALL);
            preview.setForeground(UiTheme.MUTED);
            add(name);
            add(preview);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends ConvEntry> list, ConvEntry value,
                                                      int index, boolean selected, boolean focus) {
            name.setText(value.label);
            if (value.last == null) {
                preview.setText("暂无消息");
            } else {
                String text = value.last.getContent().replace('\n', ' ');
                if (text.length() > 22) {
                    text = text.substring(0, 22) + "…";
                }
                preview.setText(LocalChatStore.formatTime(value.last.getTime()) + "  " + text);
            }
            setBackground(selected ? new Color(0xE8F0FF) : Color.WHITE);
            return this;
        }
    }
}
