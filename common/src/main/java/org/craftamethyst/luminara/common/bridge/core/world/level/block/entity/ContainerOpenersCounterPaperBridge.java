package org.craftamethyst.luminara.common.bridge.core.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface ContainerOpenersCounterPaperBridge {
    boolean bridge$isApiOpened();

    void bridge$setApiOpened(boolean opened);

    void bridge$onApiOpen(Level level, BlockPos pos, BlockState state);

    void bridge$onApiClose(Level level, BlockPos pos, BlockState state);

    void bridge$apiOpenerCountChanged(
            Level level, BlockPos pos, BlockState state, int oldCount, int newCount);
}
