package pl.dining.ui;

import pl.dining.core.PhilosopherState;

import java.awt.Color;

final class UiColors {

    static final Color BACKGROUND = new Color(0x1E1F22);
    static final Color TABLE = new Color(0x3A3226);
    static final Color TABLE_EDGE = new Color(0x5C4E3A);
    static final Color TEXT = new Color(0xDFE1E5);
    static final Color TEXT_MUTED = new Color(0x8C8F94);
    static final Color THINKING = new Color(0x4C8DF6);
    static final Color HUNGRY = new Color(0xF0A030);
    static final Color EATING = new Color(0x34C27A);
    static final Color STARVING = new Color(0xE5484D);
    static final Color DEAD = new Color(0x4A4D52);
    static final Color FORK_FREE = new Color(0xC9CDD3);
    static final Color FORK_DIRTY = new Color(0x9A6B3F);
    static final Color GRID = new Color(0x2B2D30);
    static final Color ACCENT = new Color(0x4C8DF6);

    private UiColors() {
    }

    static Color of(PhilosopherState state) {
        return switch (state) {
            case THINKING -> THINKING;
            case HUNGRY -> HUNGRY;
            case EATING -> EATING;
            case DEAD -> DEAD;
        };
    }
}
