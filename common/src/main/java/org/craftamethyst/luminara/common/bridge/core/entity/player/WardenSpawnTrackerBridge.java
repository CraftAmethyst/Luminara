package org.craftamethyst.luminara.common.bridge.core.entity.player;

public interface WardenSpawnTrackerBridge {
    int bridge$getTicksSinceLastWarning();

    void bridge$setTicksSinceLastWarning(int ticks);

    int bridge$getCooldownTicks();

    void bridge$setCooldownTicks(int ticks);

    void bridge$increaseWarningLevel();
}
