package org.craftamethyst.luminara.common.mod.server;

import com.mojang.datafixers.util.Either;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;

import org.bukkit.Chunk;
import org.bukkit.craftbukkit.v.CraftChunk;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerChunkCacheBridge;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Main-thread entry point for Paper-compatible asynchronous full chunk access. */
public final class PaperChunkAccess {
    private static final TicketType<Long> TICKET_TYPE =
            TicketType.create("luminara_async_chunk", Long::compare);
    private static final AtomicLong NEXT_TICKET = new AtomicLong();
    private static final Map<ServerLevel, WorldQueue> QUEUES =
            Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Set<Request> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Set<ServerLevel> UNLOADED_WORLDS =
            Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private PaperChunkAccess() {}

    public static CompletableFuture<Chunk> load(
            ServerLevel level, int x, int z, boolean generate, boolean urgent) {
        if (UNLOADED_WORLDS.contains(level)) {
            Request request = new Request(level, x, z, generate);
            request.completeExceptionally(new CancellationException("World is unloaded"));
            return request;
        }
        Request request = new Request(level, x, z, generate);
        if (ArclightServer.isPrimaryThread()) {
            LevelChunk loaded = level.getChunkSource().getChunkNow(x, z);
            if (loaded != null) {
                request.complete(new CraftChunk(loaded));
                return request;
            }
            enqueue(request, urgent);
        } else {
            ArclightServer.getMainThreadExecutor().execute(() -> enqueue(request, urgent));
        }
        return request;
    }

    private static void enqueue(Request request, boolean urgent) {
        if (request.isDone()) return;
        if (UNLOADED_WORLDS.contains(request.level)) {
            request.fail(new CancellationException("World unloaded during chunk request"));
            return;
        }
        synchronized (QUEUES) {
            QUEUES.computeIfAbsent(request.level, ignored -> new WorldQueue()).add(request, urgent);
        }
    }

    public static void loadWorld(ServerLevel level) {
        UNLOADED_WORLDS.remove(level);
    }

    /** Drain one FIFO batch per world at the beginning of each server tick. */
    public static void tick() {
        if (!ArclightServer.isPrimaryThread()) {
            throw new IllegalStateException("Chunk requests must be drained on the server thread");
        }
        List<Request> batch = new ArrayList<>();
        synchronized (QUEUES) {
            for (WorldQueue queue : QUEUES.values()) queue.drainUrgentTo(batch);
            for (WorldQueue queue : QUEUES.values()) queue.drainOrdinaryTo(batch);
            QUEUES.values().removeIf(WorldQueue::isEmpty);
        }
        for (Request request : batch) request.start();
    }

    /** Cancel queued work and release tickets before a world is unloaded. */
    public static void unload(ServerLevel level) {
        if (!ArclightServer.isPrimaryThread()) {
            ArclightServer.getMainThreadExecutor().execute(() -> unload(level));
            return;
        }
        UNLOADED_WORLDS.add(level);
        List<Request> requests = new ArrayList<>();
        synchronized (QUEUES) {
            WorldQueue queue = QUEUES.remove(level);
            if (queue != null) {
                queue.drainUrgentTo(requests);
                queue.drainOrdinaryTo(requests);
            }
        }
        for (Request request : ACTIVE) {
            if (request.level == level) requests.add(request);
        }
        CancellationException failure =
                new CancellationException("World unloaded during chunk load");
        for (Request request : requests) request.fail(failure);
    }

    private static final class WorldQueue {
        private final Queue<Request> urgent = new ArrayDeque<>();
        private final Queue<Request> ordinary = new ArrayDeque<>();

        private void add(Request request, boolean isUrgent) {
            (isUrgent ? urgent : ordinary).add(request);
        }

        private void drainUrgentTo(List<Request> target) {
            while (!urgent.isEmpty()) target.add(urgent.remove());
        }

        private void drainOrdinaryTo(List<Request> target) {
            while (!ordinary.isEmpty()) target.add(ordinary.remove());
        }

        private boolean isEmpty() {
            return urgent.isEmpty() && ordinary.isEmpty();
        }
    }

    private static final class Request extends CompletableFuture<Chunk> {
        private final ServerLevel level;
        private final int x;
        private final int z;
        private final boolean generate;
        private final long ticketId = NEXT_TICKET.incrementAndGet();
        private boolean ticketHeld;
        private boolean finished;

        private Request(ServerLevel level, int x, int z, boolean generate) {
            this.level = level;
            this.x = x;
            this.z = z;
            this.generate = generate;
        }

        private void start() {
            if (isDone()) return;
            try {
                LevelChunk loaded = level.getChunkSource().getChunkNow(x, z);
                if (loaded != null) {
                    completeChunk(new CraftChunk(loaded));
                    return;
                }
                ChunkPos pos = new ChunkPos(x, z);
                if (!generate) {
                    ((org.craftamethyst.luminara.common.bridge.core.world.server.ChunkMapBridge)
                                    level.getChunkSource().chunkMap)
                            .bridge$isChunkGeneratedOnDiskAsync(pos)
                            .whenComplete(
                                    (generated, failure) ->
                                            ArclightServer.getMainThreadExecutor()
                                                    .execute(
                                                            () -> {
                                                                if (failure != null)
                                                                    fail(unwrap(failure));
                                                                else if (generated == null
                                                                        || !generated)
                                                                    completeChunk(null);
                                                                else load(pos);
                                                            }));
                    return;
                }
                load(pos);
            } catch (Throwable failure) {
                fail(failure);
            }
        }

        private void load(ChunkPos pos) {
            if (isDone() || UNLOADED_WORLDS.contains(level)) {
                fail(new CancellationException("World unloaded during chunk load"));
                return;
            }
            try {
                level.getChunkSource().addRegionTicket(TICKET_TYPE, pos, 0, ticketId);
                ticketHeld = true;
                ((ServerChunkCacheBridge) level.getChunkSource()).bridge$tickDistanceManager();
                ACTIVE.add(this);
                level.getChunkSource()
                        .getChunkFuture(x, z, ChunkStatus.FULL, false)
                        .whenComplete(
                                (result, failure) ->
                                        ArclightServer.getMainThreadExecutor()
                                                .execute(() -> finish(result, failure)));
            } catch (Throwable failure) {
                fail(failure);
            }
        }

        private void finish(
                Either<
                                net.minecraft.world.level.chunk.ChunkAccess,
                                net.minecraft.server.level.ChunkHolder.ChunkLoadingFailure>
                        result,
                Throwable failure) {
            if (finished || isDone()) {
                release();
                return;
            }
            if (failure != null) {
                fail(unwrap(failure));
                return;
            }
            try {
                LevelChunk chunk = result == null ? null : (LevelChunk) result.left().orElse(null);
                if (chunk == null) {
                    fail(new IllegalStateException("Chunk load failed: " + result));
                } else {
                    completeChunk(new CraftChunk(chunk));
                }
            } catch (Throwable throwable) {
                fail(unwrap(throwable));
            }
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            boolean cancelled = super.cancel(false);
            if (cancelled) {
                if (ArclightServer.isPrimaryThread()) release();
                else ArclightServer.getMainThreadExecutor().execute(this::release);
            }
            return cancelled;
        }

        private void completeChunk(Chunk chunk) {
            if (finished) return;
            finished = true;
            super.complete(chunk);
            release();
        }

        private void fail(Throwable failure) {
            if (finished) return;
            finished = true;
            release();
            super.completeExceptionally(failure);
        }

        private void release() {
            if (!ArclightServer.isPrimaryThread()) {
                ArclightServer.getMainThreadExecutor().execute(this::release);
                return;
            }
            if (ticketHeld) {
                ticketHeld = false;
                level.getChunkSource()
                        .removeRegionTicket(TICKET_TYPE, new ChunkPos(x, z), 0, ticketId);
            }
            ACTIVE.remove(this);
        }

        private static Throwable unwrap(Throwable failure) {
            while (failure instanceof CompletionException && failure.getCause() != null) {
                failure = failure.getCause();
            }
            return failure;
        }
    }
}
