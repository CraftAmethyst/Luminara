package org.craftamethyst.luminara.common.mixin.core.world.level.block.entity;

import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;

import org.craftamethyst.luminara.common.bridge.core.tileentity.SculkSensorPaperBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SculkSensorBlockEntity.class)
public abstract class SculkSensorBlockEntityPaperMixin implements SculkSensorPaperBridge {
    @Unique private int luminara$listenerRangeOverride;

    @Override
    public int bridge$getListenerRangeOverride() {
        return this.luminara$listenerRangeOverride;
    }

    @Override
    public void bridge$setListenerRangeOverride(int range) {
        this.luminara$listenerRangeOverride = range;
    }

    @Inject(method = "getListenerRadius", at = @At("HEAD"), cancellable = true)
    private void luminara$listenerRadius(CallbackInfoReturnable<Integer> cir) {
        if (this.luminara$listenerRangeOverride > 0) {
            cir.setReturnValue(this.luminara$listenerRangeOverride);
        }
    }
}
