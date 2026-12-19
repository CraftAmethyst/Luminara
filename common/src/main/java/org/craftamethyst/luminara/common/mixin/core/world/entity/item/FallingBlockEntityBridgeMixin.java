package org.craftamethyst.luminara.common.mixin.core.world.entity.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.FallingBlockEntity;

import org.craftamethyst.luminara.common.bridge.core.entity.item.FallingBlockEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityBridgeMixin implements FallingBlockEntityBridge {
    @Unique private boolean arclight$autoExpire = true;

    @ModifyConstant(
            method = "tick",
            constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 100))
    private int arclight$disableOutOfBoundsExpiry(int ticks) {
        return arclight$autoExpire ? ticks : Integer.MAX_VALUE;
    }

    @ModifyConstant(
            method = "tick",
            constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 600))
    private int arclight$disableTimeExpiry(int ticks) {
        return arclight$autoExpire ? ticks : Integer.MAX_VALUE;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void arclight$saveAutoExpire(CompoundTag tag, CallbackInfo ci) {
        if (!arclight$autoExpire) {
            tag.putBoolean("Paper.AutoExpire", false);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void arclight$loadAutoExpire(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Paper.AutoExpire")) {
            arclight$autoExpire = tag.getBoolean("Paper.AutoExpire");
        } else {
            arclight$autoExpire = true;
        }
    }

    @Override
    public boolean bridge$doesAutoExpire() {
        return arclight$autoExpire;
    }

    @Override
    public void bridge$setAutoExpire(boolean autoExpire) {
        arclight$autoExpire = autoExpire;
    }
}
