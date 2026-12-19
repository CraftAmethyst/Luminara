package org.craftamethyst.luminara.common.bridge.core.item;

import net.minecraft.nbt.CompoundTag;

public interface ItemStackBridge extends ItemStackMetaBridge {

    CompoundTag bridge$getForgeCaps();

    void bridge$setForgeCaps(CompoundTag caps);
}
