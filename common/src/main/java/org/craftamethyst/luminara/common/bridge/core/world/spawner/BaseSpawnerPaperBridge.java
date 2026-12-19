package org.craftamethyst.luminara.common.bridge.core.world.spawner;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;

public interface BaseSpawnerPaperBridge {
    boolean bridge$isNearPlayer(Level level, BlockPos pos);

    void bridge$delay(Level level, BlockPos pos);

    void bridge$setNextSpawnData(Level level, BlockPos pos, SpawnData data);
}
