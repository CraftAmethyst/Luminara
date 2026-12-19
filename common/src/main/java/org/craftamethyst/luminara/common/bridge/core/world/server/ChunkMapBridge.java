package org.craftamethyst.luminara.common.bridge.core.world.server;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.world.level.chunk.ChunkGenerator;

import org.craftamethyst.luminara.common.mod.util.ArclightCallbackExecutor;

import java.util.function.BooleanSupplier;

public interface ChunkMapBridge {
    void bridge$tick(BooleanSupplier hasMoreTime);

    Iterable<ChunkHolder> bridge$getLoadedChunksIterable();

    void bridge$tickEntityTracker();

    ArclightCallbackExecutor bridge$getCallbackExecutor();

    ChunkHolder bridge$chunkHolderAt(long chunkPos);

    void bridge$setViewDistance(int i);

    void bridge$setTickViewDistance(int distance);

    void bridge$setChunkGenerator(ChunkGenerator generator);

    net.minecraft.world.level.chunk.ChunkAccess bridge$getChunkOrUnloading(int x, int z);

    boolean bridge$isChunkGeneratedOnDisk(net.minecraft.world.level.ChunkPos pos)
            throws java.io.IOException;

    java.util.concurrent.CompletableFuture<Boolean> bridge$isChunkGeneratedOnDiskAsync(
            net.minecraft.world.level.ChunkPos pos);

    net.minecraft.server.level.DistanceManager bridge$getDistanceManager();

    net.minecraft.world.level.levelgen.RandomState bridge$getRandomState();

    ChunkHolder bridge$getVisibleChunk(long chunkPos);

    net.minecraft.world.level.chunk.LevelChunk bridge$getSendingChunk(ChunkHolder holder);

    net.minecraft.server.level.ChunkMap.TrackedEntity bridge$getTrackedEntity(int entityId);

    java.util.List<net.minecraft.server.level.ServerPlayer> bridge$getPlayersInRange(
            net.minecraft.world.level.ChunkPos pos);

    int bridge$getMobCountNear(
            net.minecraft.server.level.ServerPlayer player,
            net.minecraft.world.entity.MobCategory category);

    void bridge$updatePlayerMobTypeMap(net.minecraft.world.entity.Entity entity);

    void bridge$updateFailurePlayerMobTypeMap(
            int chunkX, int chunkZ, net.minecraft.world.entity.MobCategory category);

    void bridge$decayPlayerMobBackoffCounts();
}
