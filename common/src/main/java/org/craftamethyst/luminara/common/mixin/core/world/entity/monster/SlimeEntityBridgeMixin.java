package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.monster.Slime;

import org.craftamethyst.luminara.common.bridge.core.entity.monster.SlimeEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Slime.class)
public abstract class SlimeEntityBridgeMixin implements SlimeEntityBridge {
    @Unique private boolean arclight$canWander = true;

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void arclight$saveWander(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("Paper.canWander", arclight$canWander);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void arclight$loadWander(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Paper.canWander")) {
            arclight$canWander = tag.getBoolean("Paper.canWander");
        } else {
            arclight$canWander = true;
        }
    }

    @Override
    public boolean bridge$canWander() {
        return arclight$canWander;
    }

    @Override
    public void bridge$setWander(boolean canWander) {
        arclight$canWander = canWander;
    }
}
