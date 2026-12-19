package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperItemEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class PaperItemEntityMobPickupMixin {
    @Inject(method = "pickUpItem", at = @At("HEAD"), cancellable = true)
    private void arclight$checkCanMobPickup(ItemEntity itemEntity, CallbackInfo ci) {
        if (!((PaperItemEntityBridge) itemEntity).bridge$canMobPickup()) {
            ci.cancel();
        }
    }
}
