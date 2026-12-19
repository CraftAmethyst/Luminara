package fixture.failures.joinclasspath;

import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {
    @Override
    public void onEnable() {
        try {
            Class.forName("fixture.base.SharedBase", true, getClass().getClassLoader());
            System.out.println("PAPER_FAILURE join-classpath unexpectedly-visible");
        } catch (ClassNotFoundException expected) {
            System.out.println("PAPER_FAILURE join-classpath isolated");
        }
    }
}
