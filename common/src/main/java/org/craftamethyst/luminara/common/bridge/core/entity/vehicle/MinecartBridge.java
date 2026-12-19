package org.craftamethyst.luminara.common.bridge.core.entity.vehicle;

import org.bukkit.util.Vector;

public interface MinecartBridge {
    double bridge$getMaxSpeed();

    void bridge$setMaxSpeed(double maxSpeed);

    boolean bridge$isSlowWhenEmpty();

    void bridge$setSlowWhenEmpty(boolean slowWhenEmpty);

    Vector bridge$getFlyingVelocityMod();

    void bridge$setFlyingVelocityMod(Vector flyingVelocityMod);

    Vector bridge$getDerailedVelocityMod();

    void bridge$setDerailedVelocityMod(Vector derailedVelocityMod);
}
