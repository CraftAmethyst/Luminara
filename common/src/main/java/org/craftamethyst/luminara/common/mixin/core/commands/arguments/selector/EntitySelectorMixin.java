package org.craftamethyst.luminara.common.mixin.core.commands.arguments.selector;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelector;

import org.craftamethyst.luminara.common.bridge.core.command.CommandSourceBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntitySelector.class)
public abstract class EntitySelectorMixin {

    @Inject(method = "checkPermissions", at = @At("HEAD"), cancellable = true)
    private void arclight$bypassSelectorPermissions(CommandSourceStack source, CallbackInfo ci) {
        if (((CommandSourceBridge) (Object) source).bridge$getBypassSelectorPermissions()) {
            ci.cancel();
        }
    }
}
