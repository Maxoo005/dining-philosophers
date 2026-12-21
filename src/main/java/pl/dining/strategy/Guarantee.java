package pl.dining.strategy;

public enum Guarantee {
    YES("Yes"),
    CONDITIONAL("With fair locks"),
    PROBABILISTIC("Probabilistic"),
    NO("No");

    private final String label;

    Guarantee(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
