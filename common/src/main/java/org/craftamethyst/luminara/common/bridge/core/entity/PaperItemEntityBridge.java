package org.craftamethyst.luminara.common.bridge.core.entity;

import net.kyori.adventure.util.TriState;

public interface PaperItemEntityBridge {
    TriState bridge$getFrictionState();

    void bridge$setFrictionState(TriState state);

    boolean bridge$canMobPickup();

    void bridge$setCanMobPickup(boolean canMobPickup);
}
