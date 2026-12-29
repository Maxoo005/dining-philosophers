package pl.dining.ui;

import pl.dining.core.SimulationConfig;
import pl.dining.core.TableState;
import pl.dining.metrics.MetricsCollector;
import pl.dining.metrics.StallStatus;
import pl.dining.simulation.SimulationEngine;
import pl.dining.strategy.StrategyType;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;

final class SimulationPanel extends JPanel {

    private static final int REFRESH_MS = 50;
    private static final int CHART_EVERY_TICKS = 5;

    private final ControlPanel controls = new ControlPanel();
    private final TableCanvas canvas = new TableCanvas();
    private final StatsPanel stats = new StatsPanel();
    private final Timer timer = new Timer(REFRESH_MS, e -> refresh());

    private SimulationEngine engine;
    private int tick;
    private long lastMeals;
    private long lastSampleNanos;
    private double windowThroughput;

    SimulationPanel() {
        super(new BorderLayout());
        add(controls, BorderLayout.WEST);
        add(canvas, BorderLayout.CENTER);
        add(stats, BorderLayout.EAST);
        controls.start.addActionListener(e -> start());
        controls.stop.addActionListener(e -> stop());
        canvas.clear(controls.selectedStrategy().toString());
        controls.strategy.addActionListener(e -> {
            if (engine == null) {
                canvas.clear(controls.selectedStrategy().toString());
            }
        });
    }

    private void start() {
        SimulationConfig config;
        try {
            config = controls.config();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid parameters", JOptionPane.WARNING_MESSAGE);
            return;
        }
        StrategyType type = controls.selectedStrategy();
        engine = new SimulationEngine(type, config);
        stats.reset();
        tick = 0;
        lastMeals = 0;
        lastSampleNanos = System.nanoTime();
        windowThroughput = 0;
        engine.start();
        controls.setRunning(true);
        timer.start();
    }

    private void stop() {
        SimulationEngine running = engine;
        if (running == null) {
            return;
        }
        controls.stop.setEnabled(false);
        Thread.ofVirtual().name("engine-stopper").start(() -> {
            running.stop();
            SwingUtilities.invokeLater(() -> {
                refresh();
                timer.stop();
                engine = null;
                controls.setRunning(false);
            });
        });
    }

    private void refresh() {
        SimulationEngine e = engine;
        if (e == null) {
            return;
        }
        long now = System.nanoTime();
        TableState.TableSnapshot snapshot = e.table().snapshot();
        MetricsCollector.LiveStats live = e.metrics().live(now);
        StallStatus stall = e.stallStatus();
        canvas.update(snapshot, live.meals(), e.strategyType().toString(), stall,
                e.stallAtMillis(), e.strategyType() == StrategyType.CHANDY_MISRA);

        if (++tick % CHART_EVERY_TICKS == 0) {
            double dt = (now - lastSampleNanos) / 1e9;
            windowThroughput = (live.totalMeals() - lastMeals) / dt;
            lastMeals = live.totalMeals();
            lastSampleNanos = now;
            stats.update(snapshot, live, e.safetyViolations(), stall, windowThroughput);
        }
    }

    void shutdown() {
        timer.stop();
        if (engine != null) {
            engine.stop();
        }
    }
}
