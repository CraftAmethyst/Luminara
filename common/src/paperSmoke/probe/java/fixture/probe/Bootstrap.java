package fixture.probe;

import fixture.base.SharedBase;
import fixture.lib.Marker;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;

import org.bukkit.plugin.java.JavaPlugin;

public final class Bootstrap implements PluginBootstrap {
    private boolean bootstrapComplete;

    @Override
    public void bootstrap(BootstrapContext context) {
        StartupLog.record("bootstrap");
        String values = SharedBase.value() + "," + Marker.value();
        StartupLog.assertObserved(
                "bootstrap-classpath",
                "base-visible,library-visible",
                values,
                values.equals("base-visible,library-visible"));
        bootstrapComplete = true;
    }

    @Override
    public JavaPlugin createPlugin(PluginProviderContext context) {
        StartupLog.record("createPlugin");
        return new Main(bootstrapComplete);
    }
}
