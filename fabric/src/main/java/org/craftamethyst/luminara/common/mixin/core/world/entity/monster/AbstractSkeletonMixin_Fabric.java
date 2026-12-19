package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.world.entity.monster.AbstractSkeleton;

import org.craftamethyst.luminara.common.bridge.core.entity.DaylightBurningEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractSkeleton.class)
public abstract class AbstractSkeletonMixin_Fabric implements DaylightBurningEntityBridge {
    @Unique private boolean shouldBurnInDay = true;

    @Override
    public boolean bridge$shouldBurnInDay() {
        return this.shouldBurnInDay;
    }

    @Override
    public void bridge$setShouldBurnInDay(boolean shouldBurnInDay) {
        this.shouldBurnInDay = shouldBurnInDay;
    }
}
