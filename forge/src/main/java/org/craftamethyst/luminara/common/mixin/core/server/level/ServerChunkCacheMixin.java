package org.craftamethyst.luminara.common.mixin.core.server.level;

import net.minecraft.server.level.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelData;

import org.bukkit.entity.SpawnCategory;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ChunkHolderBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ChunkMapBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerChunkCacheBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.TicketManagerBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;

import javax.annotation.Nullable;

@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheMixin implements ServerChunkCacheBridge {

    @Shadow @Final public ChunkMap chunkMap;

    @Shadow @Final public ServerLevel level;

    @Shadow @Final ThreadedLevelLightEngine lightEngine;

    @Shadow @Final private DistanceManager distanceManager;

    // @formatter:off
    @Shadow
    public abstract void save(boolean flush);

    @Shadow
    protected abstract void clearCache();

    @Shadow
    @Nullable
    protected abstract ChunkHolder getVisibleChunkIfPresent(long chunkPosIn);

    @Invoker("runDistanceManagerUpdates")
    public abstract boolean bridge$tickDistanceManager();

    @Accessor("lightEngine")
    public abstract ThreadedLevelLightEngine bridge$getLightManager();

    // @formatter:on

    public boolean isChunkLoaded(final int chunkX, final int chunkZ) {
        ChunkHolder chunk =
                ((ChunkMapBridge) this.chunkMap)
                        .bridge$chunkHolderAt(ChunkPos.asLong(chunkX, chunkZ));
        return (chunk != null && ((ChunkHolderBridge) chunk).bridge$getFullChunk() != null);
    }

    public LevelChunk getChunkUnchecked(int chunkX, int chunkZ) {
        ChunkHolder chunk =
                ((ChunkMapBridge) this.chunkMap)
                        .bridge$chunkHolderAt(ChunkPos.asLong(chunkX, chunkZ));
        if (chunk == null) {
            return null;
        }
        return ((ChunkHolderBridge) chunk).bridge$getFullChunkUnchecked();
    }

    @Override
    public boolean bridge$isChunkLoaded(int x, int z) {
        return isChunkLoaded(x, z);
    }

    @Override
    public void bridge$setChunkGenerator(ChunkGenerator chunkGenerator) {
        ((ChunkMapBridge) this.chunkMap).bridge$setChunkGenerator(chunkGenerator);
    }

    @Override
    public void bridge$setViewDistance(int viewDistance) {
        ((ChunkMapBridge) this.chunkMap).bridge$setViewDistance(viewDistance);
    }

    @Override
    public ChunkMap bridge$getChunkMap() {
        return this.chunkMap;
    }

    @ModifyVariable(method = "getChunkFutureMainThread", index = 4, at = @At("HEAD"))
    private boolean arclight$skipIfUnloading(boolean flag, int chunkX, int chunkZ) {
        if (flag) {
            ChunkHolder chunkholder =
                    this.getVisibleChunkIfPresent(ChunkPos.asLong(chunkX, chunkZ));
            if (chunkholder != null) {
                FullChunkStatus chunkStatus =
                        ChunkLevel.fullStatus(
                                ((ChunkHolderBridge) chunkholder).bridge$getOldTicketLevel());
                FullChunkStatus currentStatus = ChunkLevel.fullStatus(chunkholder.getTicketLevel());
                return (!chunkStatus.isOrAfter(FullChunkStatus.FULL)
                        || currentStatus.isOrAfter(FullChunkStatus.FULL));
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    @ModifyVariable(
            method = "tickChunks",
            ordinal = 0,
            name = "flag2",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z",
                            ordinal = 0,
                            shift = At.Shift.AFTER))
    private boolean arclight$noPlayer(boolean originalFlag) {
        return originalFlag && !this.level.players().isEmpty();
    }

    @Inject(method = "tickChunks", at = @At("HEAD"))
    private void arclight$resetPlayerMobCounts(CallbackInfo ci) {
        ((ChunkMapBridge) this.chunkMap).bridge$decayPlayerMobBackoffCounts();
    }

    @Redirect(
            method = "tickChunks",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/level/storage/LevelData;getGameTime()J"))
    private long arclight$ticksPer(LevelData worldInfo) {
        long gameTime = worldInfo.getGameTime();
        long ticksPer =
                ((WorldBridge) this.level)
                        .bridge$ticksPerSpawnCategory()
                        .getLong(SpawnCategory.ANIMAL);
        return ticksPer != 0L && gameTime % ticksPer == 0 ? 0 : 1;
    }

    public void close(boolean save) throws IOException {
        if (save) {
            this.save(true);
        }
        this.lightEngine.close();
        this.chunkMap.close();
    }

    public void purgeUnload() {
        this.level.getProfiler().push("purge");
        ((TicketManagerBridge) this.distanceManager).bridge$tick();
        this.bridge$tickDistanceManager();
        this.level.getProfiler().popPush("unload");
        ((ChunkMapBridge) this.chunkMap).bridge$tick(() -> true);
        this.level.getProfiler().pop();
        this.clearCache();
    }

    @Override
    public void bridge$close(boolean save) throws IOException {
        this.close(save);
    }

    @Override
    public void bridge$purgeUnload() {
        this.purgeUnload();
    }

    @Redirect(
            method = "chunkAbsent",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/server/level/ChunkHolder;getTicketLevel()I"))
    public int arclight$useOldTicketLevel(ChunkHolder chunkHolder) {
        return ((ChunkHolderBridge) chunkHolder).bridge$getOldTicketLevel();
    }
}
