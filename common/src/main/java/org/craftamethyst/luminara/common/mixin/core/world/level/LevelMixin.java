package org.craftamethyst.luminara.common.mixin.core.world.level;

import io.papermc.paper.configuration.WorldLootableSettings;

import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WritableLevelData;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.block.CraftBlock;
import org.bukkit.craftbukkit.v.block.data.CraftBlockData;
import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.craftbukkit.v.generator.CraftWorldInfo;
import org.bukkit.craftbukkit.v.generator.CustomChunkGenerator;
import org.bukkit.craftbukkit.v.generator.CustomWorldChunkManager;
import org.bukkit.craftbukkit.v.util.CraftSpawnCategory;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.bridge.core.world.border.WorldBorderBridge;
import org.craftamethyst.luminara.common.bridge.core.world.level.levelgen.ChunkGeneratorBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ChunkMapBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerChunkCacheBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerWorldBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.TicketManagerBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.TicketTypeBridge;
import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.craftamethyst.luminara.common.mod.server.world.WrappedWorlds;
import org.craftamethyst.luminara.common.mod.util.ArclightCaptures;
import org.spigotmc.ActivationRange.ActivationType;
import org.spigotmc.SpigotWorldConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.function.Supplier;

// INVOKE hooks must outrank Porting Lib's markAndNotifyBlock merge (priority 1100).
@Mixin(value = Level.class, priority = 1101)
public abstract class LevelMixin implements WorldBridge, LevelWriter {

    private boolean luminara$captureTreeGeneration;
    private boolean luminara$captureBlockStates;
    private final java.util.Map<BlockPos, org.bukkit.craftbukkit.v.block.CraftBlockState>
            luminara$capturedBlockStates = new java.util.LinkedHashMap<>();

    @Shadow @Final
    protected java.util.List<net.minecraft.world.level.block.entity.TickingBlockEntity>
            blockEntityTickers;

    @Override
    public int bridge$getTickableTileEntityCount() {
        return this.blockEntityTickers.size();
    }

    @Override
    public boolean bridge$isCapturingTreeGeneration() {
        return this.luminara$captureTreeGeneration;
    }

    @Override
    public void bridge$setCapturingTreeGeneration(boolean capturing) {
        this.luminara$captureTreeGeneration = capturing;
    }

    @Override
    public boolean bridge$isCapturingBlockStates() {
        return this.luminara$captureBlockStates;
    }

    @Override
    public void bridge$setCapturingBlockStates(boolean capturing) {
        this.luminara$captureBlockStates = capturing;
    }

    @Override
    public java.util.Map<BlockPos, org.bukkit.craftbukkit.v.block.CraftBlockState>
            bridge$getCapturedBlockStates() {
        return this.luminara$capturedBlockStates;
    }

    @Override
    public void bridge$checkCapturedTreeStateForObserverNotify(
            BlockPos position, org.bukkit.craftbukkit.v.block.CraftBlockState state) {
        ((Level) (Object) this).updateNeighborsAt(position, state.getHandle().getBlock());
    }

    @Inject(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void luminara$captureTreeBlock(
            BlockPos position,
            BlockState state,
            int flags,
            int recursionLeft,
            CallbackInfoReturnable<Boolean> cir) {
        if (!this.luminara$captureTreeGeneration) return;
        if (this.getBlockState(position).getDestroySpeed((Level) (Object) this, position) < 0.0F) {
            cir.setReturnValue(false);
            return;
        }
        org.bukkit.craftbukkit.v.block.CraftBlockState captured =
                this.luminara$capturedBlockStates.computeIfAbsent(
                        position.immutable(),
                        pos ->
                                org.bukkit.craftbukkit.v.block.CapturedBlockState.getTreeBlockState(
                                        (Level) (Object) this, pos, flags));
        captured.setFlag(flags);
        captured.setData(state);
        cir.setReturnValue(true);
    }

    @Inject(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"))
    private void luminara$captureBlockState(
            BlockPos position,
            BlockState state,
            int flags,
            int recursionLeft,
            CallbackInfoReturnable<Boolean> cir) {
        if (!this.luminara$captureBlockStates
                || this.luminara$capturedBlockStates.containsKey(position)) return;
        org.bukkit.craftbukkit.v.block.CraftBlockState captured =
                org.bukkit.craftbukkit.v.block.CapturedBlockState.getBlockState(
                        (Level) (Object) this, position, flags);
        captured.setFlag(flags);
        this.luminara$capturedBlockStates.put(position.immutable(), captured);
    }

    @Inject(
            method = "markAndNotifyBlock",
            remap = false,
            require = 0,
            at = @At("HEAD"),
            cancellable = true)
    private void luminara$deferCapturedBlockNotifications(
            BlockPos position,
            LevelChunk chunk,
            BlockState oldState,
            BlockState newState,
            int flags,
            int recursionLeft,
            CallbackInfo ci) {
        if (this.luminara$captureBlockStates) ci.cancel();
    }

    public final Object2LongOpenHashMap<SpawnCategory> ticksPerSpawnCategory =
            new Object2LongOpenHashMap<>();
    public boolean pvpMode;
    public boolean keepSpawnInMemory = true;
    public boolean populating;
    public org.bukkit.generator.ChunkGenerator generator;
    public org.spigotmc.SpigotWorldConfig spigotConfig;
    public int wakeupInactiveRemainingAnimals;
    public int wakeupInactiveRemainingVillagers;
    public int wakeupInactiveRemainingMonsters;
    public int wakeupInactiveRemainingFlying;
    public boolean preventPoiUpdated = false;
    protected CraftWorld world;
    protected org.bukkit.World.Environment environment;
    protected org.bukkit.generator.BiomeProvider biomeProvider;

    public final WorldLootableSettings paperLootableSettings = new WorldLootableSettings();
    // @formatter:on
    private boolean luminara$spawnAnimals = true;
    private boolean luminara$spawnMonsters = true;

    @Inject(method = "setSpawnSettings", at = @At("RETURN"))
    private void luminara$rememberSpawnSettings(
            boolean spawnMonsters, boolean spawnAnimals, CallbackInfo ci) {
        this.luminara$spawnMonsters = spawnMonsters;
        this.luminara$spawnAnimals = spawnAnimals;
    }

    @Override
    public boolean bridge$getSpawnAnimals() {
        return this.luminara$spawnAnimals;
    }

    @Override
    public boolean bridge$getSpawnMonsters() {
        return this.luminara$spawnMonsters;
    }

    @Shadow @Final private WorldBorder worldBorder;

    // @formatter:off
    @Invoker("getBlockEntity")
    public abstract BlockEntity arclight$invokeGetBlockEntity(BlockPos pos);

    @Shadow
    public abstract BlockState getBlockState(BlockPos pos);

    @Shadow
    public abstract WorldBorder getWorldBorder();

    @Shadow
    public abstract long getDayTime();

    @Shadow
    public abstract MinecraftServer shadow$getServer();

    @Shadow
    public abstract LevelData getLevelData();

    @Shadow
    protected abstract void sendBlockUpdated(
            BlockPos pos, BlockState oldState, BlockState newState, int flags);

    @Shadow
    public abstract ResourceKey<Level> dimension();

    @Shadow
    public abstract DimensionType dimensionType();

    @Accessor("thread")
    public abstract Thread arclight$getMainThread();

    public void arclight$constructor(
            WritableLevelData worldInfo,
            ResourceKey<Level> dimension,
            RegistryAccess registryAccess,
            final Holder<DimensionType> dimensionType,
            Supplier<ProfilerFiller> profiler,
            boolean isRemote,
            boolean isDebug,
            long seed,
            int maxNeighborUpdate) {
        throw new RuntimeException();
    }

    public void arclight$constructor(
            WritableLevelData worldInfo,
            ResourceKey<Level> dimension,
            RegistryAccess registryAccess,
            final Holder<DimensionType> dimensionType,
            Supplier<ProfilerFiller> profiler,
            boolean isRemote,
            boolean isDebug,
            long seed,
            int maxNeighborUpdate,
            org.bukkit.generator.ChunkGenerator gen,
            org.bukkit.generator.BiomeProvider biomeProvider,
            org.bukkit.World.Environment env) {
        arclight$constructor(
                worldInfo,
                dimension,
                registryAccess,
                dimensionType,
                profiler,
                isRemote,
                isDebug,
                seed,
                maxNeighborUpdate);
        this.generator = gen;
        this.environment = env;
        this.biomeProvider = biomeProvider;
        bridge$getWorld();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void arclight$init(
            WritableLevelData info,
            ResourceKey<Level> dimension,
            RegistryAccess registryAccess,
            Holder<DimensionType> dimType,
            Supplier<ProfilerFiller> profiler,
            boolean isRemote,
            boolean isDebug,
            long seed,
            int maxNeighborUpdates,
            CallbackInfo ci) {
        ((WorldBorderBridge) this.worldBorder).bridge$setWorld((Level) (Object) this);
        for (SpawnCategory spawnCategory : SpawnCategory.values()) {
            if (CraftSpawnCategory.isValidForLimits(spawnCategory)) {
                this.ticksPerSpawnCategory.put(
                        spawnCategory, this.getCraftServer().getTicksPerSpawns(spawnCategory));
            }
        }
    }

    @Override
    public void bridge$setLastPhysicsProblem(BlockPos pos) {
        org.craftamethyst.luminara.common.mod.util.WorldPhysicsTracker.setLastPhysicsProblem(pos);
    }

    @Override
    public Object2LongOpenHashMap<SpawnCategory> bridge$ticksPerSpawnCategory() {
        return this.ticksPerSpawnCategory;
    }

    public abstract ResourceKey<LevelStem> getTypeKey();

    @Override
    public ResourceKey<LevelStem> bridge$getTypeKey() {
        return getTypeKey();
    }

    @Override
    public SpigotWorldConfig bridge$spigotConfig() {
        return this.spigotConfig;
    }

    @Override
    public void bridge$replenishActivationWakeups() {
        SpigotWorldConfig config = this.spigotConfig;
        this.wakeupInactiveRemainingAnimals =
                Math.min(this.wakeupInactiveRemainingAnimals + 1, config.wakeUpInactiveAnimals);
        this.wakeupInactiveRemainingVillagers =
                Math.min(this.wakeupInactiveRemainingVillagers + 1, config.wakeUpInactiveVillagers);
        this.wakeupInactiveRemainingMonsters =
                Math.min(this.wakeupInactiveRemainingMonsters + 1, config.wakeUpInactiveMonsters);
        this.wakeupInactiveRemainingFlying =
                Math.min(this.wakeupInactiveRemainingFlying + 1, config.wakeUpInactiveFlying);
    }

    @Override
    public boolean bridge$takeActivationWakeup(ActivationType type) {
        switch (type) {
            case ANIMAL -> {
                if (this.wakeupInactiveRemainingAnimals <= 0) return false;
                this.wakeupInactiveRemainingAnimals--;
            }
            case VILLAGER -> {
                if (this.wakeupInactiveRemainingVillagers <= 0) return false;
                this.wakeupInactiveRemainingVillagers--;
            }
            case MONSTER, RAIDER -> {
                if (this.wakeupInactiveRemainingMonsters <= 0) return false;
                this.wakeupInactiveRemainingMonsters--;
            }
            case FLYING_MONSTER -> {
                if (this.wakeupInactiveRemainingFlying <= 0) return false;
                this.wakeupInactiveRemainingFlying--;
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Inject(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void arclight$hooks(
            BlockPos pos, BlockState newState, int flags, CallbackInfoReturnable<Boolean> cir) {
        if (!processCaptures(pos, newState, flags)) {
            cir.setReturnValue(false);
        }
    }

    private boolean processCaptures(BlockPos pos, BlockState newState, int flags) {
        Entity entityChangeBlock = ArclightCaptures.getEntityChangeBlock();
        if (entityChangeBlock != null) {
            if (!CraftEventFactory.callEntityChangeBlockEvent(entityChangeBlock, pos, newState)) {
                return false;
            }
        }
        return true;
    }

    @Inject(
            method = {"markAndNotifyBlock", "sendBlockUpdated"},
            require = 0,
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;updateNeighbourShapes(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;II)V"))
    private void arclight$callBlockPhysics(
            BlockPos pos,
            LevelChunk chunk,
            BlockState blockstate,
            BlockState state,
            int flags,
            int recursionLeft,
            CallbackInfo ci) {
        try {
            if (this.world != null) {
                BlockPhysicsEvent event =
                        new BlockPhysicsEvent(
                                CraftBlock.at((LevelAccessor) this, pos),
                                CraftBlockData.fromData(state));
                Bukkit.getPluginManager().callEvent(event);
                if (event.isCancelled()) {
                    ci.cancel();
                }
            }
        } catch (StackOverflowError e) {
            org.craftamethyst.luminara.common.mod.util.WorldPhysicsTracker.setLastPhysicsProblem(
                    pos);
        }
    }

    @Inject(
            method = {"markAndNotifyBlock", "sendBlockUpdated"},
            require = 0,
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;onBlockStateChange(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void arclight$preventPoiUpdate(
            BlockPos p_46605_,
            LevelChunk levelchunk,
            BlockState blockstate,
            BlockState p_46606_,
            int p_46607_,
            int p_46608_,
            CallbackInfo ci) {
        if (this.preventPoiUpdated) {
            ci.cancel();
        }
    }

    public void notifyAndUpdatePhysics(
            BlockPos blockposition,
            LevelChunk chunk,
            BlockState oldBlock,
            BlockState newBlock,
            BlockState actualBlock,
            int i,
            int j) {
        this.sendBlockUpdated(blockposition, oldBlock, newBlock, i);
    }

    public CraftServer getCraftServer() {
        return (CraftServer) Bukkit.getServer();
    }

    public CraftWorld getWorld() {
        org.craftamethyst.luminara.common.mod.server.PaperWorldFactory.configureWorld(
                (Level) (Object) this);
        if (this.world == null) {
            Optional<Field> delegate = WrappedWorlds.getDelegate(this.getClass());
            if (delegate.isPresent()) {
                try {
                    return ((WorldBridge) delegate.get().get(this)).bridge$getWorld();
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
            if (environment == null) {
                environment = ArclightServer.getEnvironment(this.getTypeKey());
            }
            if (generator == null) {
                generator =
                        getCraftServer()
                                .getGenerator(
                                        ((ServerLevelData) this.getLevelData()).getLevelName());
            }
            if (generator != null && (Object) this instanceof ServerLevel serverWorld) {
                var vanillaGenerator = serverWorld.getChunkSource().getGenerator();
                org.bukkit.generator.WorldInfo worldInfo =
                        new CraftWorldInfo(
                                (ServerLevelData) getLevelData(),
                                ((ServerWorldBridge) this).bridge$getConvertable(),
                                environment,
                                this.dimensionType(),
                                vanillaGenerator,
                                serverWorld.registryAccess().freeze());
                if (biomeProvider == null) {
                    biomeProvider = generator.getDefaultBiomeProvider(worldInfo);
                }
                if (biomeProvider != null) {
                    BiomeSource biomeSource =
                            new CustomWorldChunkManager(
                                    worldInfo,
                                    biomeProvider,
                                    serverWorld.registryAccess().registryOrThrow(Registries.BIOME));
                    ((ChunkGeneratorBridge) vanillaGenerator).bridge$setBiomeSource(biomeSource);
                }
                CustomChunkGenerator customGenerator =
                        new CustomChunkGenerator(serverWorld, vanillaGenerator, generator);
                ((ServerChunkCacheBridge) serverWorld.getChunkSource())
                        .bridge$setChunkGenerator(customGenerator);
            }
            this.world =
                    new CraftWorld(
                            (ServerLevel) (Object) this, generator, biomeProvider, environment);
            getCraftServer().addWorld(this.world);
        }
        return this.world;
    }

    public BlockEntity getBlockEntity(BlockPos pos, boolean validate) {
        return arclight$invokeGetBlockEntity(pos);
    }

    @Override
    public BlockEntity bridge$getTileEntity(BlockPos pos, boolean validate) {
        return getBlockEntity(pos, validate);
    }

    @Override
    public CraftServer bridge$getServer() {
        return (CraftServer) Bukkit.getServer();
    }

    @Override
    public CraftWorld bridge$getWorld() {
        return this.getWorld();
    }

    @Override
    public WorldLootableSettings bridge$getLootableSettings() {
        return this.paperLootableSettings;
    }

    @Override
    public boolean bridge$isPvpMode() {
        return this.pvpMode;
    }

    @Override
    public boolean bridge$isKeepSpawnInMemory() {
        return this.keepSpawnInMemory;
    }

    @Override
    public boolean bridge$isPopulating() {
        return this.populating;
    }

    @Override
    public void bridge$setPopulating(boolean populating) {
        this.populating = populating;
    }

    @Override
    public ChunkGenerator bridge$getGenerator() {
        return generator;
    }

    @Override
    public void bridge$setGenerator(ChunkGenerator generator) {
        this.generator = generator;
    }

    @Override
    public void bridge$setBiomeProvider(org.bukkit.generator.BiomeProvider biomeProvider) {
        this.biomeProvider = biomeProvider;
    }

    @Override
    public void bridge$setEnvironment(org.bukkit.World.Environment environment) {
        this.environment = environment;
    }

    @Override
    public ServerLevel bridge$getMinecraftWorld() {
        return getWorld().getHandle();
    }

    @Override
    public boolean bridge$addEntity(Entity entity, CreatureSpawnEvent.SpawnReason reason) {
        if (getWorld().getHandle() != (Object) this) {
            return ((WorldBridge) getWorld().getHandle()).bridge$addEntity(entity, reason);
        } else {
            this.bridge$pushAddEntityReason(reason);
            return this.addFreshEntity(entity);
        }
    }

    @Override
    public void bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason reason) {
        if (getWorld().getHandle() != (Object) this) {
            ((WorldBridge) getWorld().getHandle()).bridge$pushAddEntityReason(reason);
        }
    }

    @Override
    public CreatureSpawnEvent.SpawnReason bridge$getAddEntityReason() {
        if (getWorld().getHandle() != (Object) this) {
            return ((WorldBridge) getWorld().getHandle()).bridge$getAddEntityReason();
        }
        return null;
    }

    @Override
    public void bridge$setPvpMode(boolean pvp) {
        this.pvpMode = pvp;
    }

    @Override
    public void bridge$setKeepSpawnInMemory(boolean keepLoaded) {
        this.keepSpawnInMemory = keepLoaded;
    }

    @Override
    public void bridge$setTicksPerSpawns(SpawnCategory category, long ticks) {
        this.ticksPerSpawnCategory.put(category, ticks);
    }

    @Override
    public void bridge$clearCapturedBlockStates() {
        this.luminara$capturedBlockStates.clear();
    }

    @Unique
    private TicketManagerBridge arclight$getTicketManagerBridge() {
        ServerLevel serverLevel = (ServerLevel) (Object) this;
        return (TicketManagerBridge)
                ((ChunkMapBridge) serverLevel.getChunkSource().chunkMap)
                        .bridge$getDistanceManager();
    }

    @Override
    public boolean bridge$addPluginChunkTicket(int x, int z, Plugin plugin) {
        return arclight$getTicketManagerBridge()
                .bridge$addRegionTicketAtDistance(
                        TicketTypeBridge.PLUGIN_TICKET, new ChunkPos(x, z), 2, plugin);
    }

    @Override
    public boolean bridge$removePluginChunkTicket(int x, int z, Plugin plugin) {
        return arclight$getTicketManagerBridge()
                .bridge$removeRegionTicketAtDistance(
                        TicketTypeBridge.PLUGIN_TICKET, new ChunkPos(x, z), 2, plugin);
    }

    @Override
    public void bridge$removePluginChunkTickets(Plugin plugin) {
        arclight$getTicketManagerBridge()
                .bridge$removeAllTicketsFor(TicketTypeBridge.PLUGIN_TICKET, 31, plugin);
    }

    @Override
    public java.util.Collection<Plugin> bridge$getPluginChunkTickets(int x, int z) {
        return arclight$getTicketManagerBridge()
                .bridge$getPluginChunkTickets(ChunkPos.asLong(x, z));
    }

    @Override
    public java.util.Map<Plugin, java.util.Collection<Long>> bridge$getPluginChunkTickets() {
        return arclight$getTicketManagerBridge().bridge$getPluginChunkTickets();
    }
}
