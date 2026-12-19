package org.craftamethyst.luminara.common.bridge.core.entity;

public interface PaperAllayBridge {
    void bridge$setCanDuplicate(boolean canDuplicate);

    void bridge$setForceDancing(boolean forceDancing);

    net.minecraft.world.entity.animal.allay.Allay bridge$duplicateAllay();
}
