package fixture.base;

import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {
    @Override
    public void onEnable() {
        System.out.println("PAPER_PROBE PaperBase onEnable " + SharedBase.value());
    }
}
