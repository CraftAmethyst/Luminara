package org.craftamethyst.luminara.common.bridge.core.entity.projectile;

import net.minecraft.world.item.ItemStack;

import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;

public interface ArrowEntityBridge extends EntityBridge {
    void bridge$refreshEffects();

    boolean bridge$isTipped();

    ItemStack bridge$getPickupItem();

    int bridge$getLifetimeTicks();

    void bridge$setLifetimeTicks(int ticks);
}
