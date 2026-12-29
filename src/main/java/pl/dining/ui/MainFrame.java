package pl.dining.ui;

import pl.dining.app.BenchmarkService;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public final class MainFrame extends JFrame {

    public MainFrame(BenchmarkService benchmarkService) {
        super("Dining Philosophers Lab");
        SimulationPanel simulation = new SimulationPanel();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Simulation", simulation);
        tabs.addTab("Benchmark", new BenchmarkPanel(benchmarkService));
        tabs.addTab("Algorithms", new AlgorithmsPanel());
        setContentPane(tabs);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                simulation.shutdown();
            }
        });
        setMinimumSize(new Dimension(1200, 720));
        setSize(1440, 860);
        setLocationRelativeTo(null);
    }
}
