package org.craftamethyst.luminara.common.mixin.bukkit;

import org.craftamethyst.luminara.common.mod.util.remapper.generated.RemappingURLClassLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.net.URL;
import java.net.URLClassLoader;

@Mixin(targets = "io.papermc.paper.plugin.loader.PaperClasspathBuilder", remap = false)
public abstract class PaperClasspathBuilderMixin {
    @Redirect(
            method = "buildClassLoader",
            at = @At(value = "NEW", target = "java/net/URLClassLoader"))
    private URLClassLoader luminara$remapPaperLibraries(URL[] urls, ClassLoader parent) {
        return new RemappingURLClassLoader(urls, parent);
    }
}
