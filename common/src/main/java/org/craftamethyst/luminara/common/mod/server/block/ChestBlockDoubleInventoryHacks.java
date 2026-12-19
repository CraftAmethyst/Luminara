package org.craftamethyst.luminara.common.mod.server.block;

import net.minecraft.world.CompoundContainer;

import org.craftamethyst.luminara.common.bridge.core.world.level.block.ChestBlockDoubleInventoryBridge;

public class ChestBlockDoubleInventoryHacks {

    public static CompoundContainer get(Object obj) {
        return ((ChestBlockDoubleInventoryBridge) obj).arclight$getDoubleInventory();
    }

    public static boolean isInstance(Object obj) {
        return obj instanceof ChestBlockDoubleInventoryBridge;
    }
}
