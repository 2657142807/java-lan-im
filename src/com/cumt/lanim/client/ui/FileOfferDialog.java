package com.cumt.lanim.client.ui;

import com.cumt.lanim.common.FileOffer;
import com.cumt.lanim.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.atomic.AtomicBoolean;

/** 文件接收确认对话框。 */
public class FileOfferDialog extends JDialog {

    private final AtomicBoolean accepted = new AtomicBoolean(false);

    private FileOfferDialog(Frame owner, FileOffer offer) {
        super(owner, "文件传输请求", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        JPanel content = new JPanel();
        content.setBackground(java.awt.Color.WHITE);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(22, 26, 18, 26));

        JLabel title = new JLabel("收到文件传输请求");
        title.setFont(UiTheme.FONT_H1);
        title.setForeground(UiTheme.TEXT);
        JLabel from = new JLabel(offer.getFrom() + " 希望向你发送文件");
        from.setFont(UiTheme.FONT);
        from.setForeground(UiTheme.MUTED);
        JLabel name = new JLabel(offer.getFileName());
        name.setFont(UiTheme.FONT_H2);
        name.setForeground(UiTheme.PRIMARY);
        name.setBorder(new EmptyBorder(16, 0, 4, 0));
        JLabel size = new JLabel("文件大小：" + offer.getSizeText());
        size.setFont(UiTheme.FONT_SMALL);
        size.setForeground(UiTheme.MUTED);
        JLabel tip = new JLabel("接收后将保存到程序目录的 received 文件夹");
        tip.setFont(UiTheme.FONT_SMALL);
        tip.setForeground(UiTheme.MUTED);
        tip.setBorder(new EmptyBorder(8, 0, 0, 0));

        content.add(title);
        content.add(Box.createVerticalStrut(6));
        content.add(from);
        content.add(name);
        content.add(size);
        content.add(tip);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        buttons.setBackground(java.awt.Color.WHITE);
        UiTheme.FlatButton reject = UiTheme.ghostButton("拒绝");
        UiTheme.FlatButton accept = UiTheme.primaryButton("接收文件");
        buttons.add(reject);
        buttons.add(accept);

        reject.addActionListener(e -> {
            accepted.set(false);
            dispose();
        });
        accept.addActionListener(e -> {
            accepted.set(true);
            dispose();
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                accepted.set(false);
            }
        });

        add(content, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(new Dimension(440, 300));
        setLocationRelativeTo(owner);
    }

    /** 弹出对话框并返回用户是否接收。 */
    public static boolean ask(Component parent, FileOffer offer) {
        Frame owner = parent instanceof Frame ? (Frame) parent
                : (Frame) SwingUtilities.getWindowAncestor(parent);
        FileOfferDialog dialog = new FileOfferDialog(owner, offer);
        dialog.setVisible(true);
        return dialog.accepted.get();
    }
}
