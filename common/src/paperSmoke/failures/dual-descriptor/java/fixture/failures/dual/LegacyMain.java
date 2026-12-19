package fixture.failures.dual;

import org.bukkit.plugin.java.JavaPlugin;

public final class LegacyMain extends JavaPlugin {
    @Override
    public void onEnable() {
        System.out.println("PAPER_FAILURE dual legacy-selected");
    }
}
