package org.craftamethyst.luminara.common.mod.compat;

import org.bukkit.plugin.Plugin;

import java.util.logging.Logger;

/** Compatibility for EssentialsX's legacy server platform probes. */
public final class EssentialsCompatibility {

    private EssentialsCompatibility() {}

    public static Logger pluginLogger(Plugin plugin) {
        return plugin.getLogger();
    }

    public static String normalizeNmsVersion(String version) {
        return version.equals("v") ? "v1_20_R1" : version;
    }

    public static Class<?> probeServerClass(String name, Class<?> caller)
            throws ClassNotFoundException {
        if (isHybridLoaderProbe(name)) {
            throw new ClassNotFoundException(name);
        }
        return Class.forName(name, true, caller.getClassLoader());
    }

    public static Class<?> probeServerClass(String name, boolean initialize, ClassLoader loader)
            throws ClassNotFoundException {
        if (isHybridLoaderProbe(name)) {
            throw new ClassNotFoundException(name);
        }
        return Class.forName(name, initialize, loader);
    }

    private static boolean isHybridLoaderProbe(String name) {
        return name.equals("net.minecraftforge.common.MinecraftForge")
                || name.equals("net.fabricmc.loader.api.FabricLoader")
                || (name.startsWith("net.fabricmc.loader.") && name.endsWith(".KnotServer"));
    }
}
