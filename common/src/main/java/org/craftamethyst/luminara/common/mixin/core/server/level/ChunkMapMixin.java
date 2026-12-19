package org.craftamethyst.luminara.common.mixin.core.server.level;

import com.mojang.datafixers.DataFixer;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.entity.ChunkStatusUpdateListener;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.bukkit.craftbukkit.v.generator.CustomChunkGenerator;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ChunkMapBridge;
import org.craftamethyst.luminara.common.mod.util.ArclightCallbackExecutor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.annotation.Nullable;

@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin implements ChunkMapBridge {

    public final ArclightCallbackExecutor callbackExecutor = new ArclightCallbackExecutor();

    @Shadow @Mutable public ChunkGenerator generator;

    @Shadow @Final public ServerLevel level;

    @Shadow @Final @Mutable private RandomState randomState;

    @Unique
    private final com.destroystokyo.paper.util.misc.PlayerAreaMap arclight$playerMobDistanceMap =
            new com.destroystokyo.paper.util.misc.PlayerAreaMap();

    // @formatter:off
    @Shadow
    @Nullable
    protected abstract ChunkHolder getUpdatingChunkIfPresent(long chunkPosIn);

    @Shadow
    protected abstract Iterable<ChunkHolder> getChunks();

    @Shadow
    protected abstract void tick();

    @Invoker("setViewDistance")
    protected abstract void arclight$setViewDistance(int distance);

    @Invoker("tick")
    public abstract void bridge$tick(BooleanSupplier hasMoreTime);

    // @formatter:on

    @Override
    public void bridge$setViewDistance(int distance) {
        arclight$setViewDistance(distance);
    }

    @Override
    public void bridge$setTickViewDistance(int distance) {
        this.level.getChunkSource().setSimulationDistance(distance);
    }

    @Inject(method = "updatePlayerStatus", at = @At("RETURN"))
    private void arclight$updateMobSpawnPlayerStatus(
            net.minecraft.server.level.ServerPlayer player, boolean track, CallbackInfo ci) {
        if (track) this.arclight$addMobSpawnPlayer(player);
        else this.arclight$playerMobDistanceMap.remove(player);
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void arclight$updateMobSpawnPlayerMove(
            net.minecraft.server.level.ServerPlayer player, CallbackInfo ci) {
        this.arclight$addMobSpawnPlayer(player);
    }

    @Unique
    private void arclight$addMobSpawnPlayer(net.minecraft.server.level.ServerPlayer player) {
        int distance =
                ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                player)
                        .bridge$getTickViewDistance(
                                ((org.craftamethyst.luminara.common.bridge.core.world.WorldBridge)
                                                this.level)
                                        .bridge$spigotConfig()
                                        .simulationDistance);
        this.arclight$playerMobDistanceMap.addOrUpdate(
                player, player.chunkPosition().x, player.chunkPosition().z, Math.max(0, distance));
    }

    @Override
    public int bridge$getMobCountNear(
            net.minecraft.server.level.ServerPlayer player,
            net.minecraft.world.entity.MobCategory category) {
        var state =
                (org.craftamethyst.luminara.common.bridge.core.entity.player
                                .ServerPlayerPaperStateBridge)
                        player;
        return state.bridge$getMobCounts()[category.ordinal()]
                + state.bridge$getMobBackoffCounts()[category.ordinal()];
    }

    @Override
    public void bridge$updatePlayerMobTypeMap(net.minecraft.world.entity.Entity entity) {
        if (!((org.craftamethyst.luminara.common.bridge.core.server.level.ServerLevelBridge)
                        this.level)
                .bridge$getPaperConfig()
                .entities
                .spawning
                .perPlayerMobSpawns) return;
        var players = this.arclight$playerMobDistanceMap.getObjectsInRange(entity.chunkPosition());
        if (players == null) return;
        int index = entity.getType().getCategory().ordinal();
        Object[] backingPlayers = players.getBackingSet();
        for (Object value : backingPlayers)
            if (value instanceof net.minecraft.server.level.ServerPlayer player)
                ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                player)
                        .bridge$getMobCounts()[index]++;
    }

    @Override
    public void bridge$updateFailurePlayerMobTypeMap(
            int chunkX, int chunkZ, net.minecraft.world.entity.MobCategory category) {
        if (!((org.craftamethyst.luminara.common.bridge.core.server.level.ServerLevelBridge)
                        this.level)
                .bridge$getPaperConfig()
                .entities
                .spawning
                .perPlayerMobSpawns) return;
        var players = this.arclight$playerMobDistanceMap.getObjectsInRange(chunkX, chunkZ);
        if (players == null) return;
        int index = category.ordinal();
        Object[] backingPlayers = players.getBackingSet();
        for (Object value : backingPlayers)
            if (value instanceof net.minecraft.server.level.ServerPlayer player)
                ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                player)
                        .bridge$getMobBackoffCounts()[index]++;
    }

    @Override
    public void bridge$decayPlayerMobBackoffCounts() {
        for (net.minecraft.server.level.ServerPlayer player : this.level.players()) {
            int[] counts =
                    ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                            .ServerPlayerPaperStateBridge)
                                    player)
                            .bridge$getMobCounts();
            int[] backoff =
                    ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                            .ServerPlayerPaperStateBridge)
                                    player)
                            .bridge$getMobBackoffCounts();
            java.util.Arrays.fill(counts, 0);
            for (int i = 0; i < backoff.length; i++) backoff[i] = Math.max(0, backoff[i] - 1);
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void arclight$updateRandom(
            ServerLevel p_214836_,
            LevelStorageSource.LevelStorageAccess p_214837_,
            DataFixer p_214838_,
            StructureTemplateManager p_214839_,
            Executor p_214840_,
            BlockableEventLoop p_214841_,
            LightChunkGetter p_214842_,
            ChunkGenerator p_214843_,
            ChunkProgressListener p_214844_,
            ChunkStatusUpdateListener p_214845_,
            Supplier p_214846_,
            int p_214847_,
            boolean p_214848_,
            CallbackInfo ci) {
        this.bridge$setChunkGenerator(this.generator);
    }

    @Redirect(
            method = "upgradeChunkTag",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;dimension()Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<LevelStem> arclight$useTypeKey(ServerLevel serverWorld) {
        return ((WorldBridge) serverWorld).bridge$getTypeKey();
    }

    @Override
    public ArclightCallbackExecutor bridge$getCallbackExecutor() {
        return this.callbackExecutor;
    }

    @Override
    public ChunkHolder bridge$chunkHolderAt(long chunkPos) {
        return getUpdatingChunkIfPresent(chunkPos);
    }

    @Override
    public net.minecraft.world.level.chunk.ChunkAccess bridge$getChunkOrUnloading(int x, int z) {
        ChunkHolder holder =
                this.getUpdatingChunkIfPresent(net.minecraft.world.level.ChunkPos.asLong(x, z));
        return holder == null ? null : holder.getLastAvailable();
    }

    @Override
    public boolean bridge$isChunkGeneratedOnDisk(net.minecraft.world.level.ChunkPos pos)
            throws java.io.IOException {
        ChunkStorage storage = (ChunkStorage) (Object) this;
        net.minecraft.nbt.CompoundTag data = storage.read(pos).join().orElse(null);
        if (data == null) return false;
        net.minecraft.nbt.CompoundTag chunkData =
                data.contains("Level") ? data.getCompound("Level") : data;
        net.minecraft.world.level.chunk.ChunkStatus status =
                net.minecraft.world.level.chunk.ChunkStatus.byName(chunkData.getString("Status"));
        return status != null && status.isOrAfter(net.minecraft.world.level.chunk.ChunkStatus.FULL);
    }

    @Override
    public java.util.concurrent.CompletableFuture<Boolean> bridge$isChunkGeneratedOnDiskAsync(
            net.minecraft.world.level.ChunkPos pos) {
        return ((ChunkStorage) (Object) this)
                .read(pos)
                .thenApply(
                        data -> {
                            if (data.isEmpty()) return false;
                            net.minecraft.nbt.CompoundTag chunkData =
                                    data.get().contains("Level")
                                            ? data.get().getCompound("Level")
                                            : data.get();
                            net.minecraft.world.level.chunk.ChunkStatus status =
                                    net.minecraft.world.level.chunk.ChunkStatus.byName(
                                            chunkData.getString("Status"));
                            return status != null
                                    && status.isOrAfter(
                                            net.minecraft.world.level.chunk.ChunkStatus.FULL);
                        });
    }

    @Override
    public Iterable<ChunkHolder> bridge$getLoadedChunksIterable() {
        return this.getChunks();
    }

    @Override
    public void bridge$tickEntityTracker() {
        this.tick();
    }

    @Override
    public void bridge$setChunkGenerator(ChunkGenerator generator) {
        this.generator = generator;
        if (generator instanceof CustomChunkGenerator custom) {
            generator = custom.getDelegate();
        }
        if (generator instanceof NoiseBasedChunkGenerator noisebasedchunkgenerator) {
            this.randomState =
                    RandomState.create(
                            noisebasedchunkgenerator.generatorSettings().value(),
                            this.level.registryAccess().lookupOrThrow(Registries.NOISE),
                            this.level.getSeed());
        } else {
            this.randomState =
                    RandomState.create(
                            NoiseGeneratorSettings.dummy(),
                            this.level.registryAccess().lookupOrThrow(Registries.NOISE),
                            this.level.getSeed());
        }
    }

    @Override
    public net.minecraft.server.level.DistanceManager bridge$getDistanceManager() {
        return ((ChunkMap) (Object) this).distanceManager;
    }

    @Override
    public RandomState bridge$getRandomState() {
        return this.randomState;
    }

    @Override
    public ChunkHolder bridge$getVisibleChunk(long chunkPos) {
        return this.getUpdatingChunkIfPresent(chunkPos);
    }

    @Override
    public net.minecraft.world.level.chunk.LevelChunk bridge$getSendingChunk(ChunkHolder holder) {
        return ((org.craftamethyst.luminara.common.bridge.core.world.server.ChunkHolderBridge)
                        holder)
                .bridge$getFullChunk();
    }

    @Override
    public ChunkMap.TrackedEntity bridge$getTrackedEntity(int entityId) {
        return ((ChunkMap) (Object) this).entityMap.get(entityId);
    }

    @Override
    public java.util.List<net.minecraft.server.level.ServerPlayer> bridge$getPlayersInRange(
            net.minecraft.world.level.ChunkPos pos) {
        int viewDistance = ((WorldBridge) this.level).bridge$spigotConfig().viewDistance + 1;
        return this.level.players().stream()
                .filter(
                        player ->
                                Math.abs(player.chunkPosition().x - pos.x) <= viewDistance
                                        && Math.abs(player.chunkPosition().z - pos.z)
                                                <= viewDistance)
                .toList();
    }
}
