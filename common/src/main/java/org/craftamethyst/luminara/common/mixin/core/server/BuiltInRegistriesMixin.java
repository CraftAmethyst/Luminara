package org.craftamethyst.luminara.common.mixin.core.server;

import net.minecraft.core.registries.BuiltInRegistries;

import org.craftamethyst.luminara.common.mod.server.PaperPluginLifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltInRegistries.class)
public abstract class BuiltInRegistriesMixin {

    @Inject(
            method = "bootStrap",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/core/registries/BuiltInRegistries;createContents()V",
                            shift = At.Shift.AFTER))
    private static void arclight$bootstrapPaperPlugins(CallbackInfo ci) {
        PaperPluginLifecycle.bootstrap();
    }
}
