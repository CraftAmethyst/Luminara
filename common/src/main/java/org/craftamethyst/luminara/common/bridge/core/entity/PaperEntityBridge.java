package org.craftamethyst.luminara.common.bridge.core.entity;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public interface PaperEntityBridge {
    boolean bridge$isPersistentInvisibility();

    void bridge$setPersistentInvisibility(boolean invisible);

    int bridge$getMaxAirSupply();

    void bridge$setMaxAirSupply(int ticks);

    record WatchdogMove(Vec3 start, Vec3 movement) {}

    WatchdogMove bridge$getWatchdogMove();

    RandomSource bridge$getRandom();
}
