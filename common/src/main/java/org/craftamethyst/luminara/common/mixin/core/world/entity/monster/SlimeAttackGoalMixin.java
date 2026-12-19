package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.world.entity.monster.Slime;

import org.craftamethyst.luminara.common.bridge.core.entity.monster.SlimeEntityBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.monster.Slime$SlimeAttackGoal")
public abstract class SlimeAttackGoalMixin {
    @Shadow @Final private Slime slime;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void arclight$checkWander(CallbackInfoReturnable<Boolean> cir) {
        if (!((SlimeEntityBridge) slime).bridge$canWander()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
    private void arclight$checkWanderWhileActive(CallbackInfoReturnable<Boolean> cir) {
        if (!((SlimeEntityBridge) slime).bridge$canWander()) {
            cir.setReturnValue(false);
        }
    }
}
