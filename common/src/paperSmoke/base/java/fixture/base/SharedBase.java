package fixture.base;

public final class SharedBase {
    private SharedBase() {}

    public static String value() {
        return "base-visible";
    }
}
