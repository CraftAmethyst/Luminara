package org.craftamethyst.luminara.common.bridge.core.world;

import io.papermc.paper.configuration.WorldLootableSettings;

import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.dimension.LevelStem;

import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.block.CraftBlockState;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.generator.ChunkGenerator;
import org.spigotmc.ActivationRange.ActivationType;
import org.spigotmc.SpigotWorldConfig;

import java.util.Map;

public interface WorldBridge extends IWorldWriterBridge, IWorldBridge {
    int bridge$getTickableTileEntityCount();

    boolean bridge$isCapturingTreeGeneration();

    void bridge$setCapturingTreeGeneration(boolean capturing);

    boolean bridge$isCapturingBlockStates();

    void bridge$setCapturingBlockStates(boolean capturing);

    Map<BlockPos, CraftBlockState> bridge$getCapturedBlockStates();

    void bridge$checkCapturedTreeStateForObserverNotify(BlockPos position, CraftBlockState state);

    CraftServer bridge$getServer();

    WorldLootableSettings bridge$getLootableSettings();

    CraftWorld bridge$getWorld();

    boolean bridge$isPvpMode();

    boolean bridge$isKeepSpawnInMemory();

    boolean bridge$isPopulating();

    void bridge$setPopulating(boolean populating);

    ChunkGenerator bridge$getGenerator();

    BlockEntity bridge$getTileEntity(BlockPos pos, boolean validate);

    SpigotWorldConfig bridge$spigotConfig();

    void bridge$replenishActivationWakeups();

    boolean bridge$takeActivationWakeup(ActivationType type);

    Object2LongOpenHashMap<SpawnCategory> bridge$ticksPerSpawnCategory();

    ResourceKey<LevelStem> bridge$getTypeKey();

    void bridge$setLastPhysicsProblem(BlockPos pos);

    void bridge$setPvpMode(boolean pvp);

    void bridge$setKeepSpawnInMemory(boolean keepLoaded);

    void bridge$setTicksPerSpawns(SpawnCategory category, long ticks);

    void bridge$clearCapturedBlockStates();

    boolean bridge$addPluginChunkTicket(int x, int z, org.bukkit.plugin.Plugin plugin);

    boolean bridge$removePluginChunkTicket(int x, int z, org.bukkit.plugin.Plugin plugin);

    void bridge$removePluginChunkTickets(org.bukkit.plugin.Plugin plugin);

    java.util.Collection<org.bukkit.plugin.Plugin> bridge$getPluginChunkTickets(int x, int z);

    java.util.Map<org.bukkit.plugin.Plugin, java.util.Collection<Long>>
            bridge$getPluginChunkTickets();

    boolean bridge$getSpawnAnimals();

    boolean bridge$getSpawnMonsters();

    void bridge$setGenerator(ChunkGenerator generator);

    void bridge$setBiomeProvider(org.bukkit.generator.BiomeProvider biomeProvider);

    void bridge$setEnvironment(org.bukkit.World.Environment environment);
}
