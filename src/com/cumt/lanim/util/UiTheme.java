package com.cumt.lanim.util;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Enumeration;

/** 统一的界面主题：字体、配色与常用控件。 */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0x2F6BFF);
    public static final Color PRIMARY_DARK = new Color(0x1E4FD8);
    public static final Color BG = new Color(0xF4F6FB);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xE3E8F0);
    public static final Color SUCCESS = new Color(0x16A34A);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color BUBBLE_SELF = new Color(0xDCE8FF);
    public static final Color BUBBLE_OTHER = new Color(0xFFFFFF);

    public static final Font FONT = new Font("Microsoft YaHei", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Microsoft YaHei", Font.PLAIN, 11);
    public static final Font FONT_BOLD = new Font("Microsoft YaHei", Font.BOLD, 13);
    public static final Font FONT_TITLE = new Font("Microsoft YaHei", Font.BOLD, 20);
    public static final Font FONT_H1 = new Font("Microsoft YaHei", Font.BOLD, 16);
    public static final Font FONT_H2 = new Font("Microsoft YaHei", Font.BOLD, 14);

    private UiTheme() {
    }

    /** 安装 Nimbus 外观并统一字体与配色。 */
    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // 使用默认外观
        }
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource) {
                UIManager.put(key, new FontUIResource(FONT));
            }
        }
        UIManager.put("control", BG);
        UIManager.put("nimbusBase", new Color(0x3B6FE0));
        UIManager.put("nimbusFocus", PRIMARY);
        UIManager.put("nimbusSelectionBackground", PRIMARY);
        UIManager.put("text", TEXT);
        UIManager.put("List.selectionBackground", new Color(0xE8F0FF));
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("Table.alternateRowColor", new Color(0xF7F9FC));
    }

    public static RoundedPanel card(int radius) {
        RoundedPanel panel = new RoundedPanel(radius, CARD);
        panel.setBorder(new EmptyBorder(12, 14, 12, 14));
        return panel;
    }

    /** 圆角面板。 */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color fill;

        public RoundedPanel(int radius, Color fill) {
            this.radius = radius;
            this.fill = fill;
            setOpaque(false);
        }

        public void setFill(Color fill) {
            this.fill = fill;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** 扁平圆角按钮，带悬停与按下效果。 */
    public static class FlatButton extends JButton {
        private final Color normal;
        private final Color hover;
        private final Color pressed;
        private Color current;

        public FlatButton(String text, Color normal, Color hover, Color pressed) {
            super(text);
            this.normal = normal;
            this.hover = hover;
            this.pressed = pressed;
            this.current = normal;
            setForeground(Color.WHITE);
            setFont(FONT_BOLD);
            setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    current = FlatButton.this.hover;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    current = FlatButton.this.normal;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    current = FlatButton.this.pressed;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    current = FlatButton.this.hover;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isEnabled() ? current : new Color(0xC9D2E3));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static FlatButton primaryButton(String text) {
        return new FlatButton(text, PRIMARY, new Color(0x4A7DFF), PRIMARY_DARK);
    }

    public static FlatButton successButton(String text) {
        return new FlatButton(text, SUCCESS, new Color(0x22B357), new Color(0x12833B));
    }

    public static FlatButton dangerButton(String text) {
        return new FlatButton(text, DANGER, new Color(0xEF4444), new Color(0xB91C1C));
    }

    public static FlatButton ghostButton(String text) {
        FlatButton button = new FlatButton(text, new Color(0xEEF2FB), new Color(0xE1E8F7), new Color(0xD5DFF2));
        button.setForeground(TEXT);
        return button;
    }

    public static void padding(JComponent component, int top, int left, int bottom, int right) {
        component.setBorder(new EmptyBorder(top, left, bottom, right));
    }
}
