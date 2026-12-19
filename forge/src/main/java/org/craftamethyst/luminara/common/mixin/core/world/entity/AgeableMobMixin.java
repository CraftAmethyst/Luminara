package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.AgeableEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(AgeableMob.class)
public abstract class AgeableMobMixin extends PathfinderMobMixin implements AgeableEntityBridge {

    public boolean ageLocked;

    // @formatter:off
    @Shadow
    public abstract boolean isBaby();

    @Shadow
    @Nullable
    public abstract AgeableMob getBreedOffspring(ServerLevel world, AgeableMob mate);

    // @formatter:on

    @Shadow
    public abstract void setAge(int age);

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void arclight$writeAgeLocked(CompoundTag compound, CallbackInfo ci) {
        compound.putBoolean("AgeLocked", ageLocked);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void arclight$readAgeLocked(CompoundTag compound, CallbackInfo ci) {
        ageLocked = compound.getBoolean("AgeLocked");
    }

    @Redirect(
            method = "aiStep",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/Level;isClientSide:Z"))
    private boolean arclight$tickIfNotLocked(Level world) {
        return world.isClientSide || ageLocked;
    }

    @Override
    public boolean bridge$isAgeLocked() {
        return this.ageLocked;
    }

    @Override
    public void bridge$setAgeLocked(boolean locked) {
        this.ageLocked = locked;
    }
}
