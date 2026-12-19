package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.world.entity.monster.Endermite;

import org.craftamethyst.luminara.common.bridge.core.entity.monster.EndermiteEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Endermite.class)
public abstract class EndermiteEntityBridgeMixin implements EndermiteEntityBridge {
    @Shadow public int life;

    @Override
    public int bridge$getLifetimeTicks() {
        return life;
    }

    @Override
    public void bridge$setLifetimeTicks(int ticks) {
        life = ticks;
    }
}
