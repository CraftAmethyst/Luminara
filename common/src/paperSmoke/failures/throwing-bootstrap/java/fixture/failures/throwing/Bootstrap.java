package fixture.failures.throwing;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;

import org.bukkit.plugin.java.JavaPlugin;

public final class Bootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext context) {
        throw new IllegalStateException("fixture bootstrap failure");
    }

    @Override
    public JavaPlugin createPlugin(PluginProviderContext context) {
        throw new AssertionError("createPlugin must not follow failed bootstrap");
    }
}
