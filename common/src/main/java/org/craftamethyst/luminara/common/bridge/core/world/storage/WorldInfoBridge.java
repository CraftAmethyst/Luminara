package org.craftamethyst.luminara.common.bridge.core.world.storage;

import com.mojang.serialization.Lifecycle;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelSettings;

public interface WorldInfoBridge {
    void bridge$setWorld(ServerLevel world);

    ServerLevel bridge$getWorld();

    LevelSettings bridge$getWorldSettings();

    Lifecycle bridge$getLifecycle();

    void bridge$setHardcore(boolean hardcore);

    net.minecraft.world.level.WorldDataConfiguration bridge$getDataConfiguration();

    void bridge$setCustomDimensions(
            net.minecraft.core.Registry<net.minecraft.world.level.dimension.LevelStem> dimensions);

    void bridge$setLevelName(String name);
}
