package org.craftamethyst.luminara.common.mixin.core.server.level;

import com.mojang.datafixers.util.Either;
import com.mojang.logging.LogUtils;

import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.thread.ProcessorMailbox;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LevelLightEngine;

import org.craftamethyst.luminara.common.bridge.core.world.server.ThreadedLevelLightEngineBridge;
import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import javax.annotation.Nullable;

@Mixin(ThreadedLevelLightEngine.class)
public abstract class ThreadedLevelLightEngineMixin extends LevelLightEngine
        implements ThreadedLevelLightEngineBridge {
    @Unique private static final Logger luminara$relightLogger = LogUtils.getLogger();

    @Unique
    private static final TicketType<Long> luminara$relightTicket =
            TicketType.create("luminara_relight", Long::compare);

    @Unique
    private static final int luminara$relightTicketDistance =
            ChunkLevel.byStatus(ChunkStatus.LIGHT);

    @Shadow @Final private ProcessorMailbox<Runnable> taskMailbox;
    @Unique private long luminara$nextRelightId;

    protected ThreadedLevelLightEngineMixin(
            LightChunkGetter chunkSource, boolean hasBlockLight, boolean hasSkyLight) {
        super(chunkSource, hasBlockLight, hasSkyLight);
    }

    @Shadow
    private void runUpdate() {
        throw new AssertionError();
    }

    @Override
    public int bridge$relight(
            Set<ChunkPos> chunks, Consumer<ChunkPos> onChunk, IntConsumer onComplete) {
        ServerLevel level = (ServerLevel) this.levelHeightAccessor;
        if (!level.getServer().isSameThread()) {
            throw new IllegalStateException("Relighting must be requested on the server thread");
        }

        ServerChunkCache source = level.getChunkSource();
        List<ChunkPos> accepted = new ArrayList<>();
        for (ChunkPos pos : chunks) {
            if (luminara$getRelightableChunk(source, pos) != null) {
                accepted.add(pos);
            }
        }

        Executor mainThread = ArclightServer.getMainThreadExecutor();
        if (accepted.isEmpty()) {
            mainThread.execute(() -> onComplete.accept(0));
            return 0;
        }

        long ticketId = this.luminara$nextRelightId++;
        for (ChunkPos pos : accepted) {
            source.addRegionTicket(
                    luminara$relightTicket, pos, luminara$relightTicketDistance, ticketId);
        }

        int[] relit = {0};
        CompletableFuture<?>[] updates = new CompletableFuture<?>[accepted.size()];
        for (int i = 0; i < accepted.size(); i++) {
            ChunkPos pos = accepted.get(i);
            CompletableFuture<ChunkAccess> update =
                    this.taskMailbox.askEither(
                            reply ->
                                    () -> {
                                        ChunkAccess chunk;
                                        try {
                                            chunk = this.luminara$relightChunk(source, pos);
                                        } catch (Exception failure) {
                                            reply.tell(Either.right(failure));
                                            return;
                                        }
                                        reply.tell(Either.left(chunk));
                                    });
            updates[i] =
                    update.whenCompleteAsync(
                            (chunk, failure) -> {
                                try {
                                    if (failure != null) {
                                        luminara$relightLogger.error(
                                                "Failed to relight chunk {}", pos, failure);
                                    } else if (chunk != null) {
                                        chunk.setUnsaved(true);
                                        List<ServerPlayer> players =
                                                source.chunkMap.getPlayers(pos, false);
                                        if (!players.isEmpty()) {
                                            ClientboundLightUpdatePacket packet =
                                                    new ClientboundLightUpdatePacket(
                                                            pos, this, null, null);
                                            for (ServerPlayer player : players) {
                                                player.connection.send(packet);
                                            }
                                        }
                                        ++relit[0];
                                        onChunk.accept(pos);
                                    }
                                } finally {
                                    source.removeRegionTicket(
                                            luminara$relightTicket,
                                            pos,
                                            luminara$relightTicketDistance,
                                            ticketId);
                                }
                            },
                            mainThread);
        }
        CompletableFuture.allOf(updates).thenRun(() -> onComplete.accept(relit[0]));
        return accepted.size();
    }

    @Unique
    @Nullable
    private static ChunkAccess luminara$getRelightableChunk(ServerChunkCache source, ChunkPos pos) {
        LightChunk candidate = source.getChunkForLighting(pos.x, pos.z);
        return candidate instanceof ChunkAccess chunk
                        && chunk.isLightCorrect()
                        && chunk.getStatus().isOrAfter(ChunkStatus.LIGHT)
                ? chunk
                : null;
    }

    @Unique
    @Nullable
    private ChunkAccess luminara$relightChunk(ServerChunkCache source, ChunkPos pos) {
        // Flush existing PRE_UPDATE/POST_UPDATE work before rechecking the live light storage.
        this.runUpdate();
        ChunkAccess chunk = luminara$getRelightableChunk(source, pos);
        if (chunk == null) {
            return null;
        }

        // Reset the vanilla storage exactly as ThreadedLevelLightEngine.updateChunkStatus does.
        // Clearing queued section data and section states invalidates the old light instead of
        // merely checking block nodes against stale values.
        super.retainData(pos, false);
        super.setLightEnabled(pos, false);
        for (int sectionY = this.getMinLightSection();
                sectionY < this.getMaxLightSection();
                sectionY++) {
            SectionPos section = SectionPos.of(pos, sectionY);
            super.queueSectionData(LightLayer.BLOCK, section, null);
            super.queueSectionData(LightLayer.SKY, section, null);
        }
        for (int sectionY = this.levelHeightAccessor.getMinSection();
                sectionY < this.levelHeightAccessor.getMaxSection();
                sectionY++) {
            super.updateSectionStatus(SectionPos.of(pos, sectionY), true);
        }

        // Recreate section storage for non-empty sections, seed both light sources, then let the
        // vanilla decrease/increase passes propagate into neighboring sections.
        for (int sectionY = this.levelHeightAccessor.getMinSection();
                sectionY < this.levelHeightAccessor.getMaxSection();
                sectionY++) {
            SectionPos section = SectionPos.of(pos, sectionY);
            if (!chunk.getSections()[sectionY - this.levelHeightAccessor.getMinSection()]
                    .hasOnlyAir()) {
                super.updateSectionStatus(section, false);
            }
        }
        super.setLightEnabled(pos, true);
        super.propagateLightSources(pos);
        super.runLightUpdates();
        chunk.setLightCorrect(true);
        return chunk;
    }
}
