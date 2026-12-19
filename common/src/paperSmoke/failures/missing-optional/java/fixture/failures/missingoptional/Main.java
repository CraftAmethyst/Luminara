package fixture.failures.missingoptional;

import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {
    @Override
    public void onEnable() {
        System.out.println("PAPER_FAILURE missing-optional enabled");
    }
}
