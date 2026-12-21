package pl.dining.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

final class BarChartPanel extends JPanel {

    record Bar(String label, double value, double error, boolean failed) {
    }

    private String title = "";
    private String unit = "";
    private List<Bar> bars = List.of();

    BarChartPanel() {
        setBackground(UiColors.BACKGROUND);
        setPreferredSize(new Dimension(520, 360));
    }

    void show(String title, String unit, List<Bar> bars) {
        this.title = title;
        this.unit = unit;
        this.bars = List.copyOf(bars);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiColors.TEXT);
            g2.setFont(getFont().deriveFont(Font.BOLD, 13f));
            g2.drawString(title, 12, 20);
            if (bars.isEmpty()) {
                g2.setColor(UiColors.TEXT_MUTED);
                g2.drawString("Run a benchmark to see results", 12, 48);
                return;
            }
            g2.setFont(getFont().deriveFont(11f));
            FontMetrics fm = g2.getFontMetrics();
            int labelW = bars.stream().mapToInt(b -> fm.stringWidth(b.label())).max().orElse(100) + 16;
            int top = 34;
            int rowH = Math.max(14, Math.min(28, (getHeight() - top - 10) / bars.size()));
            int plotW = getWidth() - labelW - 120;
            double max = bars.stream().mapToDouble(b -> b.value() + b.error()).max().orElse(1);
            if (max <= 0) {
                max = 1;
            }
            for (int i = 0; i < bars.size(); i++) {
                Bar b = bars.get(i);
                int y = top + i * rowH;
                g2.setColor(UiColors.TEXT);
                g2.drawString(b.label(), 10, y + rowH / 2 + fm.getAscent() / 2 - 2);
                int w = (int) Math.round(b.value() / max * plotW);
                Color c = b.failed() ? UiColors.STARVING : UiColors.ACCENT;
                g2.setColor(c);
                g2.fillRoundRect(labelW, y + 3, Math.max(2, w), rowH - 6, 6, 6);
                int labelX = labelW + Math.max(2, w) + 8;
                if (b.error() > 0) {
                    int e1 = (int) Math.round((b.value() - b.error()) / max * plotW);
                    int e2 = (int) Math.round((b.value() + b.error()) / max * plotW);
                    labelX = labelW + Math.max(w, e2) + 8;
                    int cy = y + rowH / 2;
                    g2.setColor(UiColors.TEXT);
                    g2.drawLine(labelW + e1, cy, labelW + e2, cy);
                    g2.drawLine(labelW + e1, cy - 4, labelW + e1, cy + 4);
                    g2.drawLine(labelW + e2, cy - 4, labelW + e2, cy + 4);
                }
                g2.setColor(UiColors.TEXT_MUTED);
                String v = b.value() >= 100 ? String.format("%.0f", b.value()) : String.format("%.3f", b.value());
                g2.drawString(v + " " + unit, labelX, y + rowH / 2 + fm.getAscent() / 2 - 2);
            }
        } finally {
            g2.dispose();
        }
    }
}
