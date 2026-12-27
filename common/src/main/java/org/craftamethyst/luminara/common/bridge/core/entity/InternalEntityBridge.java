package org.craftamethyst.luminara.common.bridge.core.entity;

import org.bukkit.craftbukkit.v.entity.CraftEntity;

public interface InternalEntityBridge {
    CraftEntity internal$getBukkitEntity();

    default void internal$unsetRemoved() {}
}
