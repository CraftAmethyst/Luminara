package org.craftamethyst.luminara.fabric;

import io.izzel.arclight.mixin.injector.EjectorInfo;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import org.craftamethyst.luminara.common.mod.ArclightCommon;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;

/** Installs platform services before mixins are applied. */
public final class LuminaraFabricPreLaunch implements PreLaunchEntrypoint {

    @Override
    public void onPreLaunch() {
        // JLine otherwise trusts TERM on Windows and probes xterm-kitty with infocmp,
        // which is neither available nor meaningful for the native Windows console.
        if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
            System.setProperty("org.jline.terminal.type", "windows");
        }
        InjectionInfo.register(EjectorInfo.class);
        if (ArclightCommon.instance() == null) {
            ArclightCommon.install(new FabricCommonApi());
        }
        if (FabricLoader.getInstance().getEnvironmentType() != net.fabricmc.api.EnvType.SERVER) {
            throw new IllegalStateException("Luminara only runs on a dedicated Fabric server");
        }
    }
}
