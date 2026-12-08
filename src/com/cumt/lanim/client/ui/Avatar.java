package com.cumt.lanim.client.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 圆形文字头像，颜色由用户名哈希决定。 */
public class Avatar extends JComponent {

    private static final Color[] COLORS = {
            new Color(0x2F6BFF), new Color(0x7C3AED), new Color(0x0EA5E9),
            new Color(0x10B981), new Color(0xF59E0B), new Color(0xEF4444),
            new Color(0x8B5CF6), new Color(0x14B8A6)
    };

    private final String name;
    private final int size;

    public Avatar(String name, int size) {
        this.name = name == null ? "?" : name;
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int colorIndex = Math.abs(name.hashCode()) % COLORS.length;
        Color base = COLORS[colorIndex];
        g2.setPaint(new GradientPaint(0, 0, base.brighter(), size, size, base.darker()));
        g2.fillOval(0, 0, size - 1, size - 1);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, Math.max(11, size / 2 - 2)));
        String text = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        FontMetrics fm = g2.getFontMetrics();
        int x = (size - fm.stringWidth(text)) / 2;
        int y = (size - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, x, y);
        g2.dispose();
    }
}
