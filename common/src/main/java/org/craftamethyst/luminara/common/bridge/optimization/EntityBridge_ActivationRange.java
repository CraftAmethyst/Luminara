package org.craftamethyst.luminara.common.bridge.optimization;

import org.spigotmc.ActivationRange.ActivationType;

public interface EntityBridge_ActivationRange {
    void bridge$inactiveTick();

    void bridge$updateActivation();

    ActivationType bridge$getActivationType();

    boolean bridge$isDefaultActivationState();

    boolean bridge$isInsidePortal();

    long bridge$getActivatedTick();

    void bridge$setActivatedTick(long tick);

    long bridge$getActivatedImmunityTick();

    void bridge$setTemporarilyActive(boolean active);
}
