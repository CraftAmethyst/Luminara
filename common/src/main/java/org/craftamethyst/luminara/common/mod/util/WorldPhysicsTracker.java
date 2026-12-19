package org.craftamethyst.luminara.common.mod.util;

import net.minecraft.core.BlockPos;

public final class WorldPhysicsTracker {
    private static volatile BlockPos lastPhysicsProblem;

    private WorldPhysicsTracker() {}

    public static BlockPos getLastPhysicsProblem() {
        return lastPhysicsProblem;
    }

    public static void setLastPhysicsProblem(BlockPos position) {
        lastPhysicsProblem = position;
    }
}
