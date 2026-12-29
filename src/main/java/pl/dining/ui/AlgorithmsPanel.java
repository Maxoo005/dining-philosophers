package pl.dining.ui;

import pl.dining.export.ReportTable;
import pl.dining.export.ReportTables;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;

final class AlgorithmsPanel extends JPanel {

    AlgorithmsPanel() {
        super(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        ReportTable catalogue = ReportTables.strategiesTable();
        DefaultTableModel model = new DefaultTableModel(
                catalogue.rows().stream().map(row -> row.toArray()).toArray(Object[][]::new),
                catalogue.headers().toArray()) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.getColumnModel().getColumn(7).setPreferredWidth(520);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }
}
