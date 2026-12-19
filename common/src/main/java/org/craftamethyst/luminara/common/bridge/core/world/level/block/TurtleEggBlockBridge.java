package org.craftamethyst.luminara.common.bridge.core.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface TurtleEggBlockBridge {
    void bridge$decreaseEggs(Level world, BlockPos pos, BlockState state);
}
