package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.world.entity.LightningBolt;

import org.craftamethyst.luminara.common.bridge.core.entity.LightningBoltBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LightningBolt.class)
public abstract class LightningBoltBridgeMixin implements LightningBoltBridge {
    @Shadow private int flashes;

    @Override
    public int bridge$getFlashCount() {
        return flashes;
    }

    @Override
    public void bridge$setFlashCount(int flashes) {
        this.flashes = flashes;
    }
}
