package org.craftamethyst.luminara.common.bridge.core.world.server;

import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkGenerator;

import java.io.IOException;

public interface ServerChunkCacheBridge {
    void bridge$close(boolean save) throws IOException;

    void bridge$purgeUnload();

    boolean bridge$tickDistanceManager();

    boolean bridge$isChunkLoaded(int x, int z);

    ThreadedLevelLightEngine bridge$getLightManager();

    void bridge$setChunkGenerator(ChunkGenerator chunkGenerator);

    void bridge$setViewDistance(int viewDistance);

    net.minecraft.server.level.ChunkMap bridge$getChunkMap();
}
