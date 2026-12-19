package org.craftamethyst.luminara.common.bridge.core.world.level.levelgen;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;

public interface ChunkGeneratorBridge {
    void bridge$applyBiomeDecoration(
            WorldGenLevel level,
            ChunkAccess chunkAccess,
            StructureManager structureManager,
            boolean vanilla);

    void bridge$setBiomeSource(BiomeSource biomeSource);
}
