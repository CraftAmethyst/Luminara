package org.craftamethyst.luminara.common.mod.server;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.RandomSequences;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.PrimaryLevelData;

import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;

import java.util.List;
import java.util.concurrent.Executor;

public final class PaperWorldFactory {
    private static final ThreadLocal<WorldConfiguration> WORLD_CONFIGURATION = new ThreadLocal<>();

    private record WorldConfiguration(
            World.Environment environment, ChunkGenerator generator, BiomeProvider biomeProvider) {}

    private PaperWorldFactory() {}

    public static void configureWorld(Level level) {
        WorldConfiguration configuration = WORLD_CONFIGURATION.get();
        if (configuration == null) {
            return;
        }
        WorldBridge world = (WorldBridge) level;
        world.bridge$setGenerator(configuration.generator());
        world.bridge$setEnvironment(configuration.environment());
        world.bridge$setBiomeProvider(configuration.biomeProvider());
    }

    public static ServerLevel create(
            MinecraftServer server,
            Executor backgroundExecutor,
            LevelStorageSource.LevelStorageAccess levelSave,
            PrimaryLevelData levelData,
            ResourceKey<Level> dimension,
            LevelStem levelStem,
            ChunkProgressListener statusListener,
            boolean isDebug,
            long seed,
            List<CustomSpawner> specialSpawners,
            boolean shouldBeTicking,
            RandomSequences randomSequences,
            World.Environment environment,
            ChunkGenerator generator,
            BiomeProvider biomeProvider) {
        WORLD_CONFIGURATION.set(new WorldConfiguration(environment, generator, biomeProvider));
        ServerLevel level;
        try {
            level =
                    new ServerLevel(
                            server,
                            backgroundExecutor,
                            levelSave,
                            levelData,
                            dimension,
                            levelStem,
                            statusListener,
                            isDebug,
                            seed,
                            specialSpawners,
                            shouldBeTicking,
                            randomSequences);
        } finally {
            WORLD_CONFIGURATION.remove();
        }
        ((WorldBridge) level).bridge$getWorld();
        return level;
    }
}
