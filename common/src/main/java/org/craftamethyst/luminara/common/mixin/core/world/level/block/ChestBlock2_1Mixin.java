package org.craftamethyst.luminara.common.mixin.core.world.level.block;

import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;

import org.craftamethyst.luminara.common.bridge.core.world.level.block.ChestBlockDoubleInventoryBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net/minecraft/world/level/block/ChestBlock$2$1")
public class ChestBlock2_1Mixin implements ChestBlockDoubleInventoryBridge {

    @Shadow(aliases = {"f_51614_", "val$container"})
    private Container container;

    @Override
    public CompoundContainer arclight$getDoubleInventory() {
        return (CompoundContainer) this.container;
    }
}
