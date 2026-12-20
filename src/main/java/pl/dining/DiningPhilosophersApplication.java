package pl.dining;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.Arrays;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DiningPhilosophersApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(DiningPhilosophersApplication.class)
                .headless(!isGuiMode(args))
                .run(args);
    }

    static boolean isGuiMode(String[] args) {
        boolean cliSaysOther = Arrays.stream(args)
                .anyMatch(a -> a.startsWith("--dining.mode=") && !a.equalsIgnoreCase("--dining.mode=gui"));
        String env = System.getenv("DINING_MODE");
        boolean envSaysOther = env != null && !env.equalsIgnoreCase("gui");
        return !cliSaysOther && !envSaysOther;
    }
}
