package org.craftamethyst.luminara.common.bridge.core.world.server;

import net.minecraft.world.level.ChunkPos;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public interface ThreadedLevelLightEngineBridge {
    /** Queues eligible chunks from the server thread and returns the number accepted. */
    int bridge$relight(Set<ChunkPos> chunks, Consumer<ChunkPos> onChunk, IntConsumer onComplete);
}
