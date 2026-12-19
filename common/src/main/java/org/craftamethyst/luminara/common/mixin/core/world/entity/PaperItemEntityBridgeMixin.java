package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.kyori.adventure.util.TriState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperItemEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class PaperItemEntityBridgeMixin implements PaperItemEntityBridge {
    @Unique private TriState arclight$paperFrictionState = TriState.NOT_SET;
    @Unique private boolean arclight$canMobPickup = true;

    @Redirect(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 arclight$applyPaperItemFriction(Vec3 movement, double x, double y, double z) {
        if (arclight$paperFrictionState == TriState.FALSE) return movement.multiply(1.0D, y, 1.0D);
        return movement.multiply(x, y, z);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void arclight$savePaperFrictionState(CompoundTag tag, CallbackInfo ci) {
        if (arclight$paperFrictionState != TriState.NOT_SET) {
            tag.putString("Paper.FrictionState", arclight$paperFrictionState.toString());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void arclight$loadPaperFrictionState(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Paper.FrictionState")) {
            String state = tag.getString("Paper.FrictionState");
            try {
                arclight$paperFrictionState = TriState.valueOf(state);
            } catch (Exception ignored) {
                com.mojang.logging.LogUtils.getLogger()
                        .error("Unknown friction state " + state + " for " + this);
            }
        }
    }

    @Override
    public TriState bridge$getFrictionState() {
        return arclight$paperFrictionState;
    }

    @Override
    public void bridge$setFrictionState(TriState state) {
        arclight$paperFrictionState = state;
    }

    @Override
    public boolean bridge$canMobPickup() {
        return arclight$canMobPickup;
    }

    @Override
    public void bridge$setCanMobPickup(boolean canMobPickup) {
        arclight$canMobPickup = canMobPickup;
    }
}
