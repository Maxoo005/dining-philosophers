package pl.dining.ui;

import pl.dining.core.PhilosopherState;
import pl.dining.core.TableState;
import pl.dining.metrics.StallStatus;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

final class TableCanvas extends JPanel {

    private static final long STARVING_NANOS = 2_000_000_000L;

    private TableState.TableSnapshot snapshot;
    private long[] meals = new long[0];
    private String title = "";
    private StallStatus stall = StallStatus.NONE;
    private long stallAtMs = -1;
    private boolean showDirtyForks;

    TableCanvas() {
        setBackground(UiColors.BACKGROUND);
        setPreferredSize(new Dimension(620, 620));
    }

    void update(TableState.TableSnapshot snapshot, long[] meals, String title, StallStatus stall,
                long stallAtMs, boolean showDirtyForks) {
        this.snapshot = snapshot;
        this.meals = meals;
        this.title = title;
        this.stall = stall;
        this.stallAtMs = stallAtMs;
        this.showDirtyForks = showDirtyForks;
        repaint();
    }

    void clear(String title) {
        this.snapshot = null;
        this.title = title;
        this.stall = StallStatus.NONE;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            paintScene(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintScene(Graphics2D g) {
        int w = getWidth();
        int h = getHeight();
        double cx = w / 2.0;
        double cy = h / 2.0 + 10;
        double radius = Math.min(w, h - 60) * 0.36;

        g.setColor(UiColors.TEXT);
        g.setFont(getFont().deriveFont(Font.BOLD, 16f));
        drawCentered(g, title, cx, 28);

        double tableR = radius * 0.74;
        g.setColor(UiColors.TABLE);
        g.fill(new Ellipse2D.Double(cx - tableR, cy - tableR, 2 * tableR, 2 * tableR));
        g.setColor(UiColors.TABLE_EDGE);
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Double(cx - tableR, cy - tableR, 2 * tableR, 2 * tableR));

        if (snapshot == null) {
            g.setColor(UiColors.TEXT_MUTED);
            g.setFont(getFont().deriveFont(14f));
            drawCentered(g, "Choose an algorithm and press Start", cx, cy);
            return;
        }

        int n = snapshot.states().length;
        double step = 2 * Math.PI / n;
        double seatR = Math.max(14, Math.min(38, Math.PI * radius / n * 0.55));
        long now = System.nanoTime();

        for (int f = 0; f < n; f++) {
            double base = -Math.PI / 2 + f * step - step / 2;
            int holder = snapshot.forkHolders()[f];
            double angle = base;
            double rr = tableR * 0.80;
            if (holder != TableState.FREE) {
                double holderAngle = -Math.PI / 2 + holder * step;
                angle = base + angleDiff(holderAngle, base) * 0.55;
                rr = tableR * 0.93;
            }
            Color color = showDirtyForks && snapshot.forkDirty()[f] ? UiColors.FORK_DIRTY : UiColors.FORK_FREE;
            if (holder != TableState.FREE && !showDirtyForks) {
                color = UiColors.of(snapshot.states()[holder]).brighter();
            }
            drawFork(g, cx, cy, angle, rr, seatR, color);
        }

        Font labelFont = getFont().deriveFont(Font.BOLD, (float) Math.max(10, seatR * 0.55));
        Font mealsFont = getFont().deriveFont((float) Math.max(10, seatR * 0.42));
        for (int p = 0; p < n; p++) {
            double a = -Math.PI / 2 + p * step;
            double px = cx + Math.cos(a) * radius;
            double py = cy + Math.sin(a) * radius;
            PhilosopherState s = snapshot.states()[p];
            g.setColor(UiColors.of(s));
            g.fill(new Ellipse2D.Double(px - seatR, py - seatR, 2 * seatR, 2 * seatR));

            boolean starving = s == PhilosopherState.HUNGRY && now - snapshot.stateSinceNanos()[p] > STARVING_NANOS;
            g.setStroke(new BasicStroke(starving ? 4f : 2f));
            g.setColor(starving ? UiColors.STARVING : UiColors.BACKGROUND.brighter());
            g.draw(new Ellipse2D.Double(px - seatR, py - seatR, 2 * seatR, 2 * seatR));

            if (s == PhilosopherState.DEAD) {
                double k = seatR * 0.55;
                g.setColor(UiColors.STARVING);
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(px - k, py - k, px + k, py + k));
                g.draw(new Line2D.Double(px - k, py + k, px + k, py - k));
            }
            g.setColor(s == PhilosopherState.DEAD ? UiColors.TEXT_MUTED : Color.WHITE);
            g.setFont(labelFont);
            drawCentered(g, "P" + p, px, py);

            g.setFont(mealsFont);
            g.setColor(UiColors.TEXT);
            long eaten = p < meals.length ? meals[p] : 0;
            String mealsText = s == PhilosopherState.DEAD ? "starved (" + eaten + " meals)" : eaten + " meals";
            double halfText = g.getFontMetrics().stringWidth(mealsText) / 2.0;
            double tx = cx + Math.cos(a) * (radius + seatR + 10 + halfText);
            double ty = cy + Math.sin(a) * (radius + seatR + 16);
            drawCentered(g, mealsText, tx, ty);
        }

        paintLegend(g, h);
        int dead = 0;
        for (PhilosopherState s : snapshot.states()) {
            if (s == PhilosopherState.DEAD) {
                dead++;
            }
        }
        if (dead == n) {
            paintBanner(g, cx, cy, "ALL " + n + " PHILOSOPHERS STARVED");
        } else if (stall.isFailure()) {
            paintBanner(g, cx, cy, stall.label().toUpperCase() + (stallAtMs >= 0 ? "  after " + stallAtMs + " ms" : ""));
        } else if (dead > 0) {
            g.setFont(getFont().deriveFont(Font.BOLD, 14f));
            g.setColor(UiColors.STARVING);
            drawCentered(g, dead + " of " + n + " starved to death", cx, cy);
        }
    }

    private void drawFork(Graphics2D g, double cx, double cy, double angle, double r, double seatR, Color c) {
        double len = Math.max(12, seatR * 0.9);
        double x1 = cx + Math.cos(angle) * (r - len / 2);
        double y1 = cy + Math.sin(angle) * (r - len / 2);
        double x2 = cx + Math.cos(angle) * (r + len / 2);
        double y2 = cy + Math.sin(angle) * (r + len / 2);
        g.setColor(c);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static double angleDiff(double target, double source) {
        double d = target - source;
        while (d > Math.PI) {
            d -= 2 * Math.PI;
        }
        while (d <= -Math.PI) {
            d += 2 * Math.PI;
        }
        return d;
    }

    private void paintLegend(Graphics2D g, int h) {
        g.setFont(getFont().deriveFont(12f));
        int x = 14;
        int y = h - 18;
        x = legendItem(g, x, y, UiColors.THINKING, "thinking");
        x = legendItem(g, x, y, UiColors.HUNGRY, "hungry");
        x = legendItem(g, x, y, UiColors.EATING, "eating");
        x = legendItem(g, x, y, UiColors.STARVING, "hungry > 2 s");
        x = legendItem(g, x, y, UiColors.DEAD, "dead");
        if (showDirtyForks) {
            legendItem(g, x, y, UiColors.FORK_DIRTY, "dirty fork");
        }
    }

    private int legendItem(Graphics2D g, int x, int y, Color c, String label) {
        g.setColor(c);
        g.fill(new Ellipse2D.Double(x, y - 10, 12, 12));
        g.setColor(UiColors.TEXT_MUTED);
        g.drawString(label, x + 17, y);
        return x + 30 + g.getFontMetrics().stringWidth(label);
    }

    private void paintBanner(Graphics2D g, double cx, double cy, String text) {
        g.setFont(getFont().deriveFont(Font.BOLD, 20f));
        FontMetrics fm = g.getFontMetrics();
        int bw = fm.stringWidth(text) + 40;
        int bh = fm.getHeight() + 16;
        g.setColor(new Color(0xE5, 0x48, 0x4D, 220));
        g.fillRoundRect((int) (cx - bw / 2.0), (int) (cy - bh / 2.0), bw, bh, 16, 16);
        g.setColor(Color.WHITE);
        drawCentered(g, text, cx, cy);
    }

    private static void drawCentered(Graphics2D g, String text, double x, double y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (float) (x - fm.stringWidth(text) / 2.0), (float) (y + (fm.getAscent() - fm.getDescent()) / 2.0));
    }
}
