package com.flowershop.view;

import com.flowershop.utils.Fmt;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.List;

/** Biểu đồ cột đơn giản vẽ bằng Graphics2D (không cần thư viện ngoài). */
public class BarChartPanel extends JPanel {
    private static final int MAX_BARS = 24;

    private List<String> labels = List.of();
    private List<BigDecimal> values = List.of();

    public BarChartPanel() {
        setBackground(Color.WHITE);
    }

    /** Hiển thị tối đa 24 cột gần nhất. */
    public void setData(List<String> labels, List<BigDecimal> values) {
        int from = Math.max(0, labels.size() - MAX_BARS);
        this.labels = labels.subList(from, labels.size());
        this.values = values.subList(from, values.size());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(Theme.FONT.deriveFont(12f));
        FontMetrics fm = g2.getFontMetrics();
        int w = getWidth();
        int h = getHeight();

        if (values.isEmpty()) {
            String msg = "Chưa có dữ liệu để vẽ biểu đồ";
            g2.setColor(Theme.MUTED);
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        int left = 16;
        int right = 16;
        int top = 28;
        int bottom = 30;
        int plotW = w - left - right;
        int plotH = h - top - bottom;
        BigDecimal max = values.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        if (max.signum() <= 0) {
            max = BigDecimal.ONE;
        }

        g2.setColor(Theme.BORDER);
        g2.drawLine(left, top + plotH, left + plotW, top + plotH);

        int n = values.size();
        double slot = (double) plotW / n;
        int barW = (int) Math.max(6, Math.min(60, slot * 0.6));
        for (int i = 0; i < n; i++) {
            int barH = (int) Math.round(values.get(i).doubleValue() / max.doubleValue() * plotH);
            int x = (int) (left + i * slot + (slot - barW) / 2);
            int y = top + plotH - barH;
            g2.setColor(Theme.GREEN_DARK);
            g2.fillRoundRect(x, y, barW, Math.max(barH, 1), 6, 6);

            String value = Fmt.compact(values.get(i));
            g2.setColor(Theme.TEXT);
            g2.drawString(value, x + (barW - fm.stringWidth(value)) / 2, y - 4);

            String label = labels.get(i);
            // Rút gọn nhãn dài (ví dụ 2026-11-26 -> 11-26) để không chồng lên nhau
            if (slot < fm.stringWidth(label) + 6 && label.length() > 5) {
                label = label.substring(label.length() - 5);
            }
            g2.drawString(label, (int) (left + i * slot + (slot - fm.stringWidth(label)) / 2),
                    top + plotH + 18);
        }
        g2.dispose();
    }
}
