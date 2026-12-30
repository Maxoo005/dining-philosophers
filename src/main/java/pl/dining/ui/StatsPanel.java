package pl.dining.ui;

import pl.dining.core.PhilosopherState;
import pl.dining.core.TableState;
import pl.dining.metrics.MetricsCollector;
import pl.dining.metrics.StallStatus;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

final class StatsPanel extends JPanel {

    private final JLabel meals = value();
    private final JLabel throughput = value();
    private final JLabel jain = value();
    private final JLabel eatingNow = value();
    private final JLabel violations = value();
    private final JLabel status = value();
    private final JLabel dead = value();
    private final LiveChart throughputChart =
            new LiveChart("Throughput", "meals/s", UiColors.EATING, 120, null);
    private final LiveChart fairnessChart =
            new LiveChart("Jain index", "", UiColors.ACCENT, 120, 1.0);
    private final PhilosopherTableModel model = new PhilosopherTableModel();

    StatsPanel() {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setPreferredSize(new Dimension(440, 600));

        JPanel numbers = new JPanel(new GridLayout(4, 4, 6, 4));
        numbers.add(label("Meals"));
        numbers.add(meals);
        numbers.add(label("Meals/s"));
        numbers.add(throughput);
        numbers.add(label("Jain index"));
        numbers.add(jain);
        numbers.add(label("Eating now"));
        numbers.add(eatingNow);
        numbers.add(label("Violations"));
        numbers.add(violations);
        numbers.add(label("Status"));
        numbers.add(status);
        numbers.add(label("Starved"));
        numbers.add(dead);

        JPanel charts = new JPanel();
        charts.setLayout(new BoxLayout(charts, BoxLayout.Y_AXIS));
        charts.add(throughputChart);
        charts.add(fairnessChart);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(numbers, BorderLayout.NORTH);
        top.add(charts, BorderLayout.CENTER);

        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        table.setRowHeight(22);
        table.getColumnModel().getColumn(1).setCellRenderer(new StateRenderer());
        int[] widths = {34, 78, 50, 56, 78, 78, 50};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    void update(TableState.TableSnapshot snapshot, MetricsCollector.LiveStats live, long safetyViolations,
                StallStatus stall, double windowThroughput) {
        meals.setText(String.valueOf(live.totalMeals()));
        throughput.setText(String.format("%.1f", live.throughputPerSecond()));
        jain.setText(String.format("%.3f", live.jainIndex()));
        eatingNow.setText(String.valueOf(live.eatingNow()));
        violations.setText(String.valueOf(safetyViolations));
        status.setText(stall.label());
        status.setForeground(stall.isFailure() ? UiColors.STARVING : UiColors.EATING);
        dead.setText(live.deaths() + " / " + live.meals().length);
        dead.setForeground(live.deaths() > 0 ? UiColors.STARVING : UiColors.TEXT);
        model.update(snapshot, live);
        throughputChart.add(windowThroughput);
        fairnessChart.add(live.jainIndex());
    }

    void reset() {
        throughputChart.reset();
        fairnessChart.reset();
        model.update(null, null);
        for (JLabel l : new JLabel[]{meals, throughput, jain, eatingNow, violations, status, dead}) {
            l.setText("-");
        }
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(UiColors.TEXT_MUTED);
        return l;
    }

    private static JLabel value() {
        JLabel l = new JLabel("-");
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        return l;
    }

    private static final class PhilosopherTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"#", "State", "Meals", "Share %", "Avg wait ms", "Max wait ms", "Failed"};
        private TableState.TableSnapshot snapshot;
        private MetricsCollector.LiveStats live;

        void update(TableState.TableSnapshot snapshot, MetricsCollector.LiveStats live) {
            boolean structureChanged = this.snapshot == null || snapshot == null
                    || this.snapshot.states().length != snapshot.states().length;
            this.snapshot = snapshot;
            this.live = live;
            if (structureChanged) {
                fireTableDataChanged();
            } else {
                fireTableRowsUpdated(0, getRowCount() - 1);
            }
        }

        @Override
        public int getRowCount() {
            return snapshot == null ? 0 : snapshot.states().length;
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            return switch (column) {
                case 0 -> "P" + row;
                case 1 -> snapshot.states()[row];
                case 2 -> live.meals()[row];
                case 3 -> live.totalMeals() == 0 ? "-"
                        : String.format("%.1f", 100.0 * live.meals()[row] / live.totalMeals());
                case 4 -> String.format("%.1f", live.avgWaitMs()[row]);
                case 5 -> String.format("%.1f", live.maxWaitMs()[row]);
                case 6 -> live.failedAttempts()[row];
                default -> "";
            };
        }
    }

    private static final class StateRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (value instanceof PhilosopherState s) {
                c.setForeground(UiColors.of(s));
            }
            return c;
        }
    }
}
