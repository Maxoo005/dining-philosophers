package pl.dining.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

final class LiveChart extends JPanel {

    private final String title;
    private final String unit;
    private final Color color;
    private final double[] samples;
    private final Double fixedMax;
    private int count;
    private int head;

    LiveChart(String title, String unit, Color color, int capacity, Double fixedMax) {
        this.title = title;
        this.unit = unit;
        this.color = color;
        this.samples = new double[capacity];
        this.fixedMax = fixedMax;
        setBackground(UiColors.BACKGROUND);
        setPreferredSize(new Dimension(320, 150));
    }

    void add(double value) {
        samples[head] = value;
        head = (head + 1) % samples.length;
        count = Math.min(count + 1, samples.length);
        repaint();
    }

    void reset() {
        count = 0;
        head = 0;
        repaint();
    }

    private double sample(int i) {
        int start = (head - count + samples.length) % samples.length;
        return samples[(start + i) % samples.length];
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int left = 44;
            int right = 10;
            int top = 24;
            int bottom = 18;
            int pw = w - left - right;
            int ph = h - top - bottom;

            double max = fixedMax != null ? fixedMax : 1;
            if (fixedMax == null) {
                for (int i = 0; i < count; i++) {
                    max = Math.max(max, sample(i));
                }
                max = niceCeiling(max);
            }

            g2.setFont(getFont().deriveFont(Font.BOLD, 12f));
            g2.setColor(UiColors.TEXT);
            String last = count == 0 ? "-" : String.format("%.2f", sample(count - 1));
            g2.drawString(title + ": " + last + " " + unit, left, 15);

            g2.setFont(getFont().deriveFont(10f));
            for (int i = 0; i <= 4; i++) {
                int y = top + ph - i * ph / 4;
                g2.setColor(UiColors.GRID);
                g2.drawLine(left, y, left + pw, y);
                g2.setColor(UiColors.TEXT_MUTED);
                g2.drawString(format(max * i / 4), 4, y + 4);
            }
            if (count < 2) {
                return;
            }
            Path2D path = new Path2D.Double();
            for (int i = 0; i < count; i++) {
                double x = left + (double) i * pw / (samples.length - 1);
                double y = top + ph - Math.min(1, sample(i) / max) * ph;
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(path);
        } finally {
            g2.dispose();
        }
    }

    private static String format(double v) {
        return v >= 100 ? String.format("%.0f", v) : String.format("%.2f", v);
    }

    private static double niceCeiling(double v) {
        double exp = Math.pow(10, Math.floor(Math.log10(v)));
        double f = v / exp;
        double nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 5 ? 5 : 10;
        return nice * exp;
    }
}
