package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.monster.Zombie;

import org.craftamethyst.luminara.common.bridge.core.entity.DaylightBurningEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Zombie.class)
public abstract class ZombieMixin_Fabric implements DaylightBurningEntityBridge {
    @Unique private boolean shouldBurnInDay = true;

    @Override
    public boolean bridge$shouldBurnInDay() {
        return this.shouldBurnInDay;
    }

    @Override
    public void bridge$setShouldBurnInDay(boolean shouldBurnInDay) {
        this.shouldBurnInDay = shouldBurnInDay;
    }

    @Inject(method = "isSunSensitive", at = @At("HEAD"), cancellable = true)
    private void arclight$shouldBurnInDay(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(this.shouldBurnInDay);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void arclight$writeShouldBurnInDay(CompoundTag compound, CallbackInfo ci) {
        compound.putBoolean("Paper.ShouldBurnInDay", this.shouldBurnInDay);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void arclight$readShouldBurnInDay(CompoundTag compound, CallbackInfo ci) {
        if (compound.contains("Paper.ShouldBurnInDay")) {
            this.shouldBurnInDay = compound.getBoolean("Paper.ShouldBurnInDay");
        }
    }
}
