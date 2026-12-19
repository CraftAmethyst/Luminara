package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.world.entity.Mob;

import org.craftamethyst.luminara.common.bridge.core.entity.DaylightBurningEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobSunBurnMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void arclight$daylightBurning(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof DaylightBurningEntityBridge daylight
                && !daylight.bridge$shouldBurnInDay()) {
            cir.setReturnValue(false);
        }
    }
}
