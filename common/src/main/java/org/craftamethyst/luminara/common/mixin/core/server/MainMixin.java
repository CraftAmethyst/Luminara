package org.craftamethyst.luminara.common.mixin.core.server;

import joptsimple.OptionParser;
import joptsimple.OptionSet;

import net.minecraft.server.Main;

import org.craftamethyst.luminara.common.mod.server.PaperPluginLifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Main.class)
public abstract class MainMixin {
    @Redirect(
            method = "main",
            remap = false,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljoptsimple/OptionParser;parse([Ljava/lang/String;)Ljoptsimple/OptionSet;",
                            remap = false))
    private static OptionSet luminara$parsePaperOptions(OptionParser parser, String[] arguments) {
        PaperPluginLifecycle.registerOptions(parser);
        return PaperPluginLifecycle.captureOptions(parser.parse(arguments));
    }
}
