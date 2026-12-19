package org.craftamethyst.luminara.common.bridge.core.world.level.block.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity.BeeReleaseStatus;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public interface BeehivePaperBridge {
    int bridge$getMaxEntities();

    void bridge$setMaxEntities(int max);

    List<Entity> bridge$releaseBees(BlockState state, BeeReleaseStatus status, boolean force);

    void bridge$clearBees();
}
