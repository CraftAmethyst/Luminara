package org.craftamethyst.luminara.common.bridge.core.entity.projectile;

import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;

public interface DamagingProjectileEntityBridge extends EntityBridge {
    float bridge$getBukkitYield();

    void bridge$setBukkitYield(float yield);

    boolean bridge$isIncendiary();

    void bridge$setIncendiary(boolean incendiary);

    void bridge$setDirection(double x, double y, double z);
}
