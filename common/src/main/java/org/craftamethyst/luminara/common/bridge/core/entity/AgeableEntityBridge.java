package org.craftamethyst.luminara.common.bridge.core.entity;

public interface AgeableEntityBridge extends LivingEntityBridge {
    boolean bridge$isAgeLocked();

    void bridge$setAgeLocked(boolean locked);
}
