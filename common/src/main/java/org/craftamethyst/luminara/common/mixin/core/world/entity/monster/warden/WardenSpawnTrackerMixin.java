package org.craftamethyst.luminara.common.mixin.core.world.entity.monster.warden;

import net.minecraft.world.entity.monster.warden.WardenSpawnTracker;

import org.craftamethyst.luminara.common.bridge.core.entity.player.WardenSpawnTrackerBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(WardenSpawnTracker.class)
public abstract class WardenSpawnTrackerMixin implements WardenSpawnTrackerBridge {
    @Override
    @Accessor("ticksSinceLastWarning")
    public abstract int bridge$getTicksSinceLastWarning();

    @Override
    @Accessor("ticksSinceLastWarning")
    public abstract void bridge$setTicksSinceLastWarning(int ticks);

    @Override
    @Accessor("cooldownTicks")
    public abstract int bridge$getCooldownTicks();

    @Override
    @Accessor("cooldownTicks")
    public abstract void bridge$setCooldownTicks(int ticks);

    @Override
    @Invoker("increaseWarningLevel")
    public abstract void bridge$increaseWarningLevel();
}
