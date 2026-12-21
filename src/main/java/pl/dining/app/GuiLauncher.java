package pl.dining.app;

import com.formdev.flatlaf.FlatDarkLaf;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import pl.dining.ui.MainFrame;

import javax.swing.SwingUtilities;

@Component
@ConditionalOnProperty(prefix = "dining", name = "mode", havingValue = "gui", matchIfMissing = true)
public class GuiLauncher implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) {
        SwingUtilities.invokeLater(() -> {
            FlatDarkLaf.setup();
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
