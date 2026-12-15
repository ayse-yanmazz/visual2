package visual;
/**
 * GateOperation: Ortadaki matematik levhalarının yapabileceği işlemleri tanımlar.
 * 7-10 yaş çocukların dört işlem becerisini (çarpma, toplama, çıkarma, bölme) pekiştirir.
 */
public enum GateOperation {
    MULTIPLY("×"),
    ADD("+"),
    SUBTRACT("-"),
    DIVIDE("÷");

    private final String symbol;

    GateOperation(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public String format(int value) {
        return symbol + value;
    }
}
