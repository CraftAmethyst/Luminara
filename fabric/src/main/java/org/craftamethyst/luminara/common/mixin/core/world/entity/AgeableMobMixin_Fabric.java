package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.AgeableEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AgeableMob.class)
public abstract class AgeableMobMixin_Fabric implements AgeableEntityBridge {
    @Unique private boolean arclight$ageLocked;

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void arclight$writeAgeLocked(CompoundTag compound, CallbackInfo ci) {
        compound.putBoolean("AgeLocked", this.arclight$ageLocked);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void arclight$readAgeLocked(CompoundTag compound, CallbackInfo ci) {
        this.arclight$ageLocked = compound.getBoolean("AgeLocked");
    }

    @Override
    public boolean bridge$isAgeLocked() {
        return this.arclight$ageLocked;
    }

    @Override
    public void bridge$setAgeLocked(boolean locked) {
        this.arclight$ageLocked = locked;
    }

    @Redirect(
            method = "aiStep",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/Level;isClientSide:Z"))
    private boolean arclight$tickIfNotLocked(Level world) {
        return world.isClientSide || this.arclight$ageLocked;
    }
}
