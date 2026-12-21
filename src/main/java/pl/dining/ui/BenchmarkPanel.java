package pl.dining.ui;

import pl.dining.app.BenchmarkService;
import pl.dining.benchmark.BenchmarkPlan;
import pl.dining.benchmark.BenchmarkReport;
import pl.dining.benchmark.BenchmarkRunner;
import pl.dining.benchmark.BenchmarkScenario;
import pl.dining.benchmark.SummaryRow;
import pl.dining.core.ThreadMode;
import pl.dining.export.ReportTable;
import pl.dining.export.ReportTables;
import pl.dining.metrics.SimulationResult;
import pl.dining.strategy.StrategyType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

final class BenchmarkPanel extends JPanel {

    private enum Metric {
        THROUGHPUT("Throughput", "meals/s", SummaryRow::meanThroughput),
        JAIN("Jain fairness index", "", SummaryRow::meanJain),
        P95("P95 waiting time", "ms", SummaryRow::meanP95WaitMs),
        MAX_WAIT("Max waiting time", "ms", SummaryRow::worstMaxWaitMs),
        CONCURRENCY("Avg philosophers eating", "", SummaryRow::meanConcurrency);

        final String label;
        final String unit;
        final ToDoubleFunction<SummaryRow> getter;

        Metric(String label, String unit, ToDoubleFunction<SummaryRow> getter) {
            this.label = label;
            this.unit = unit;
            this.getter = getter;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final BenchmarkService service;
    private final JList<StrategyType> strategies = new JList<>(StrategyType.values());
    private final List<JCheckBox> scenarioBoxes = new ArrayList<>();
    private final JTextField philosopherCounts = new JTextField("5, 10");
    private final JCheckBox platform = new JCheckBox("Platform", true);
    private final JCheckBox virtual = new JCheckBox("Virtual", false);
    private final JSpinner repetitions = new JSpinner(new SpinnerNumberModel(3, 1, 50, 1));
    private final JSpinner warmup = new JSpinner(new SpinnerNumberModel(1, 0, 20, 1));
    private final JSpinner runMillis = new JSpinner(new SpinnerNumberModel(1000, 100, 60_000, 100));
    private final JSpinner stallMillis = new JSpinner(new SpinnerNumberModel(400, 100, 60_000, 100));
    private final JCheckBox fairLocks = new JCheckBox("Fair locks");
    private final JButton run = new JButton("Run benchmark");
    private final JButton cancel = new JButton("Cancel");
    private final JButton export = new JButton("Export to Excel + CSV");
    private final JProgressBar progress = new JProgressBar();
    private final JLabel status = new JLabel("Configure the experiment and press Run.");
    private final DefaultTableModel resultsModel = new DefaultTableModel();
    private final BarChartPanel chart = new BarChartPanel();
    private final JComboBox<Metric> metric = new JComboBox<>(Metric.values());
    private final JComboBox<String> chartGroup = new JComboBox<>();

    private JTable resultsTable;
    private BenchmarkRunner runner;
    private BenchmarkReport report;

    BenchmarkPanel(BenchmarkService service) {
        super(new BorderLayout(8, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        strategies.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        strategies.setSelectionInterval(0, StrategyType.values().length - 1);
        strategies.setVisibleRowCount(10);

        add(buildSettings(), BorderLayout.WEST);
        add(buildResults(), BorderLayout.CENTER);

        run.addActionListener(e -> runBenchmark());
        cancel.addActionListener(e -> {
            if (runner != null) {
                runner.cancel();
                status.setText("Cancelling after the current run...");
            }
        });
        export.addActionListener(e -> exportReport());
        metric.addActionListener(e -> refreshChart());
        chartGroup.addActionListener(e -> refreshChart());
        cancel.setEnabled(false);
        export.setEnabled(false);
    }

    private JPanel buildSettings() {
        JPanel scenarios = new JPanel(new GridLayout(0, 1));
        for (BenchmarkScenario s : BenchmarkScenario.standardSet()) {
            JCheckBox box = new JCheckBox(s.name(), !s.name().equals("pickup-race"));
            box.setToolTipText(s.description());
            box.putClientProperty("scenario", s);
            scenarioBoxes.add(box);
            scenarios.add(box);
        }
        JPanel threads = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        threads.add(platform);
        threads.add(virtual);

        JPanel form = new JPanel(new GridBagLayout());
        int row = 0;
        JScrollPane strategyScroll = new JScrollPane(strategies);
        strategyScroll.setPreferredSize(new Dimension(190, 210));
        row = addRow(form, row, "Strategies", strategyScroll);
        row = addRow(form, row, "Scenarios", scenarios);
        row = addRow(form, row, "Philosophers (n)", philosopherCounts);
        row = addRow(form, row, "Threads", threads);
        row = addRow(form, row, "Repetitions", repetitions);
        row = addRow(form, row, "Warm-up runs", warmup);
        row = addRow(form, row, "Run length [ms]", runMillis);
        row = addRow(form, row, "Stall timeout [ms]", stallMillis);
        addRow(form, row, "", fairLocks);

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 6));
        buttons.add(run);
        buttons.add(cancel);
        buttons.add(export);
        buttons.add(progress);
        progress.setStringPainted(true);

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createTitledBorder("Experiment"));
        panel.setPreferredSize(new Dimension(340, 600));
        panel.add(form, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildResults() {
        resultsTable = new JTable(resultsModel);
        JTable table = resultsTable;
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JPanel chartControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        chartControls.add(new JLabel("Metric"));
        chartControls.add(metric);
        chartControls.add(new JLabel("Group"));
        chartControls.add(chartGroup);

        JPanel chartPanel = new JPanel(new BorderLayout());
        chartPanel.add(chartControls, BorderLayout.NORTH);
        chartPanel.add(chart, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, chartPanel, new JScrollPane(table));
        split.setResizeWeight(0.6);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(status, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private BenchmarkPlan buildPlan() {
        List<StrategyType> selected = strategies.getSelectedValuesList();
        List<BenchmarkScenario> scenarios = scenarioBoxes.stream().filter(JCheckBox::isSelected)
                .map(b -> (BenchmarkScenario) b.getClientProperty("scenario")).toList();
        List<Integer> counts = Arrays.stream(philosopherCounts.getText().split("[,; ]+"))
                .filter(s -> !s.isBlank()).map(String::trim).map(Integer::parseInt).toList();
        List<ThreadMode> modes = new ArrayList<>();
        if (platform.isSelected()) {
            modes.add(ThreadMode.PLATFORM);
        }
        if (virtual.isSelected()) {
            modes.add(ThreadMode.VIRTUAL);
        }
        return new BenchmarkPlan(selected, scenarios, counts, modes,
                (Integer) repetitions.getValue(), (Integer) warmup.getValue(),
                Duration.ofMillis((Integer) runMillis.getValue()),
                Duration.ofMillis((Integer) stallMillis.getValue()),
                fairLocks.isSelected(), 42);
    }

    private void runBenchmark() {
        BenchmarkPlan plan;
        try {
            plan = buildPlan();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Invalid experiment: " + ex.getMessage(),
                    "Benchmark", JOptionPane.WARNING_MESSAGE);
            return;
        }
        runner = new BenchmarkRunner();
        setRunning(true);
        progress.setMaximum(plan.totalRuns());
        progress.setValue(0);
        status.setText("Running " + plan.totalRuns() + " runs, at most ~"
                + plan.estimatedDuration().toSeconds() + " s ...");

        new SwingWorker<BenchmarkReport, SimulationResult>() {
            @Override
            protected BenchmarkReport doInBackground() throws Exception {
                return service.run(plan, runner, (done, total, last) -> publish(last));
            }

            @Override
            protected void process(List<SimulationResult> chunks) {
                progress.setValue(progress.getValue() + chunks.size());
                SimulationResult last = chunks.get(chunks.size() - 1);
                status.setText(String.format("[%d/%d] %s, n=%d, %s: %.1f meals/s",
                        progress.getValue(), progress.getMaximum(), last.scenario(), last.philosophers(),
                        last.strategyName(), last.throughputPerSecond()));
            }

            @Override
            protected void done() {
                setRunning(false);
                try {
                    report = get();
                    showReport(report);
                } catch (Exception ex) {
                    status.setText("Benchmark failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void showReport(BenchmarkReport r) {
        ReportTable summary = ReportTables.summaryTable(r.summary());
        resultsModel.setDataVector(
                summary.rows().stream().map(row -> row.stream().map(BenchmarkPanel::display).toArray()).toArray(Object[][]::new),
                summary.headers().toArray());
        for (int c = 0; c < resultsTable.getColumnCount(); c++) {
            resultsTable.getColumnModel().getColumn(c).setPreferredWidth(c == 1 ? 230 : 115);
        }
        chartGroup.removeAllItems();
        r.summary().stream().map(BenchmarkPanel::groupKey).distinct().forEach(chartGroup::addItem);
        export.setEnabled(!r.results().isEmpty());
        status.setText(String.format("Done: %d runs in %d s%s", r.results().size(), r.elapsed().toSeconds(),
                r.cancelled() ? " (cancelled)" : ""));
        refreshChart();
    }

    private void refreshChart() {
        if (report == null || chartGroup.getSelectedItem() == null) {
            return;
        }
        Metric m = (Metric) metric.getSelectedItem();
        String group = (String) chartGroup.getSelectedItem();
        List<BarChartPanel.Bar> bars = report.summary().stream()
                .filter(s -> groupKey(s).equals(group))
                .map(s -> new BarChartPanel.Bar(s.strategyName(), m.getter.applyAsDouble(s),
                        m == Metric.THROUGHPUT ? s.ci95Throughput() : 0, s.stallRate() > 0))
                .toList();
        chart.show(Objects.requireNonNull(m).label + " - " + group + "   (red = deadlock/stall occurred)",
                m.unit, bars);
    }

    private static String groupKey(SummaryRow s) {
        return s.scenario() + ", n=" + s.philosophers() + ", " + s.threadMode().name().toLowerCase();
    }

    private static Object display(Object cell) {
        return cell instanceof Double d ? String.format("%.3f", d) : cell;
    }

    private void exportReport() {
        try {
            List<Path> files = service.export(report);
            int answer = JOptionPane.showConfirmDialog(this,
                    "Saved:\n" + String.join("\n", files.stream().map(p -> p.toAbsolutePath().toString()).toList())
                            + "\n\nOpen the folder?", "Export", JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(service.outputDir().toAbsolutePath().toFile());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Export",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setRunning(boolean running) {
        run.setEnabled(!running);
        cancel.setEnabled(running);
        export.setEnabled(!running && report != null);
    }

    private static int addRow(JPanel panel, int row, String label, java.awt.Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
        return row + 1;
    }
}
