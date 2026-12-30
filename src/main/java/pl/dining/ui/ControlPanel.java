package pl.dining.ui;

import pl.dining.core.SimulationConfig;
import pl.dining.core.ThreadMode;
import pl.dining.strategy.StrategyType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.Duration;

final class ControlPanel extends JPanel {

    private enum Preset {
        VISUAL("Visual (slow)"),
        FAST("Fast"),
        DEADLOCK("Deadlock demo (naive)"),
        DEADLOCK_DEATH("Deadlock -> starvation deaths"),
        STARVATION("Starvation demo");

        final String label;

        Preset(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    final JComboBox<StrategyType> strategy = new JComboBox<>(StrategyType.values());
    final JButton start = new JButton("Start");
    final JButton stop = new JButton("Stop");

    private final JTextArea description = new JTextArea(7, 24);
    private final JLabel guarantees = new JLabel();
    private final JSpinner philosophers = spinner(5, 2, 20, 1);
    private final JSpinner thinkMin = spinner(300, 0, 10_000, 50);
    private final JSpinner thinkMax = spinner(900, 0, 10_000, 50);
    private final JSpinner eatMin = spinner(300, 0, 10_000, 50);
    private final JSpinner eatMax = spinner(900, 0, 10_000, 50);
    private final JSpinner pickupDelay = spinner(0, 0, 5_000, 50);
    private final JSpinner stallTimeout = spinner(3_000, 200, 60_000, 500);
    private final JSpinner timeToDie = spinner(0, 0, 60_000, 500);
    private final JComboBox<ThreadMode> threadMode = new JComboBox<>(ThreadMode.values());
    private final JCheckBox fairLocks = new JCheckBox("Fair locks (FIFO)");
    private final JComboBox<Preset> preset = new JComboBox<>(Preset.values());

    ControlPanel() {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setPreferredSize(new Dimension(300, 600));

        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setEditable(false);
        description.setOpaque(false);
        description.setFont(description.getFont().deriveFont(12f));

        JPanel algorithm = new JPanel(new BorderLayout(0, 6));
        algorithm.setBorder(BorderFactory.createTitledBorder("Algorithm"));
        algorithm.add(strategy, BorderLayout.NORTH);
        algorithm.add(description, BorderLayout.CENTER);
        algorithm.add(guarantees, BorderLayout.SOUTH);
        strategy.addActionListener(e -> showDescription());
        showDescription();

        JPanel params = new JPanel(new GridBagLayout());
        params.setBorder(BorderFactory.createTitledBorder("Parameters"));
        int row = 0;
        row = addRow(params, row, "Demo preset", preset);
        row = addRow(params, row, "Philosophers", philosophers);
        row = addRow(params, row, "Think min [ms]", thinkMin);
        row = addRow(params, row, "Think max [ms]", thinkMax);
        row = addRow(params, row, "Eat min [ms]", eatMin);
        row = addRow(params, row, "Eat max [ms]", eatMax);
        row = addRow(params, row, "Delay between forks [ms]", pickupDelay);
        row = addRow(params, row, "Stall timeout [ms]", stallTimeout);
        row = addRow(params, row, "Time to die [ms] (0 = off)", timeToDie);
        timeToDie.setToolTipText("A philosopher waiting for forks longer than this starves: "
                + "it drops its forks and leaves the table. 0 = philosophers never die.");
        row = addRow(params, row, "Threads", threadMode);
        addRow(params, row, "", fairLocks);
        preset.addActionListener(e -> applyPreset((Preset) preset.getSelectedItem()));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        start.setFont(start.getFont().deriveFont(Font.BOLD));
        buttons.add(start);
        buttons.add(stop);
        stop.setEnabled(false);

        JPanel paramsWrapper = new JPanel(new BorderLayout());
        paramsWrapper.add(params, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.add(algorithm, BorderLayout.NORTH);
        center.add(paramsWrapper, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    StrategyType selectedStrategy() {
        return (StrategyType) strategy.getSelectedItem();
    }

    SimulationConfig config() {
        return SimulationConfig.builder()
                .philosophers(intValue(philosophers))
                .thinkTimeMillis(intValue(thinkMin), intValue(thinkMax))
                .eatTimeMillis(intValue(eatMin), intValue(eatMax))
                .pickupDelayMillis(intValue(pickupDelay))
                .stallTimeout(Duration.ofMillis(intValue(stallTimeout)))
                .timeToDieMillis(intValue(timeToDie))
                .threadMode((ThreadMode) threadMode.getSelectedItem())
                .fairLocks(fairLocks.isSelected())
                .seed(System.nanoTime())
                .build();
    }

    void setRunning(boolean running) {
        start.setEnabled(!running);
        stop.setEnabled(running);
        for (var c : new java.awt.Component[]{strategy, philosophers, thinkMin, thinkMax, eatMin, eatMax,
                pickupDelay, stallTimeout, timeToDie, threadMode, fairLocks, preset}) {
            c.setEnabled(!running);
        }
    }

    private void showDescription() {
        StrategyType t = selectedStrategy();
        description.setText(t.description() + "\n\nMechanism: " + t.mechanism()
                + "\nBreaks: " + t.brokenCondition());
        guarantees.setText("<html>Deadlock-free: <b>" + t.deadlockFree().label()
                + "</b><br>Starvation-free: <b>" + t.starvationFree().label() + "</b></html>");
    }

    private void applyPreset(Preset p) {
        switch (p) {
            case VISUAL -> set(300, 900, 300, 900, 0, 0);
            case FAST -> set(0, 20, 5, 20, 0, 0);
            case DEADLOCK -> {
                strategy.setSelectedItem(StrategyType.NAIVE);
                set(50, 150, 300, 500, 600, 0);
            }
            case DEADLOCK_DEATH -> {
                strategy.setSelectedItem(StrategyType.NAIVE);
                set(50, 400, 300, 500, 600, 2_500);
            }
            case STARVATION -> {
                strategy.setSelectedItem(StrategyType.TANENBAUM_MONITOR);
                set(0, 30, 400, 900, 0, 0);
            }
        }
    }

    private void set(int tMin, int tMax, int eMin, int eMax, int delay, int dieAfter) {
        thinkMin.setValue(tMin);
        thinkMax.setValue(tMax);
        eatMin.setValue(eMin);
        eatMax.setValue(eMax);
        pickupDelay.setValue(delay);
        timeToDie.setValue(dieAfter);
    }

    private static int addRow(JPanel panel, int row, String label, java.awt.Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
        return row + 1;
    }

    private static JSpinner spinner(int value, int min, int max, int step) {
        return new JSpinner(new SpinnerNumberModel(value, min, max, step));
    }

    private static int intValue(JSpinner s) {
        return ((Number) s.getValue()).intValue();
    }
}
