package org.craftamethyst.luminara.common.bridge.core.item;

import net.minecraft.world.item.Item;

public interface ItemStackMetaBridge {
    void bridge$setItem(Item item);

    void bridge$convertStack(int version);
}
