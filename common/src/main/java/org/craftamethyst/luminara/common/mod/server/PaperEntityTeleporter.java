package org.craftamethyst.luminara.common.mod.server;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.entity.CraftEntity;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class PaperEntityTeleporter {
    private PaperEntityTeleporter() {}

    public static CompletableFuture<Boolean> teleportAsync(
            CraftEntity craftEntity, Entity entity, Location location, TeleportCause cause) {
        if (location == null || location.getWorld() == null) {
            throw new IllegalArgumentException("location and location world must be non-null");
        }
        location.checkFinite();
        Location destination = location.clone();
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        ArclightServer.getMainThreadExecutor()
                .execute(
                        () -> {
                            if (result.isCancelled()) return;
                            try {
                                if (entity.isRemoved()
                                        || !(destination.getWorld()
                                                instanceof CraftWorld targetWorld)
                                        || Bukkit.getWorld(targetWorld.getUID()) != targetWorld) {
                                    result.complete(false);
                                    return;
                                }

                                ServerLevel targetHandle = targetWorld.getHandle();
                                AABB box =
                                        entity.getDimensions(entity.getPose())
                                                .makeBoundingBox(
                                                        destination.getX(),
                                                        destination.getY(),
                                                        destination.getZ());
                                int minX = (Mth.floor(box.minX - 1.0E-7D) - 3) >> 4;
                                int maxX = (Mth.floor(box.maxX + 1.0E-7D) + 3) >> 4;
                                int minZ = (Mth.floor(box.minZ - 1.0E-7D) - 3) >> 4;
                                int maxZ = (Mth.floor(box.maxZ + 1.0E-7D) + 3) >> 4;
                                List<CompletableFuture<Chunk>> loads = new ArrayList<>();
                                boolean urgent = entity instanceof ServerPlayer;
                                for (int x = minX; x <= maxX; x++) {
                                    for (int z = minZ; z <= maxZ; z++) {
                                        loads.add(
                                                PaperChunkAccess.load(
                                                        targetHandle, x, z, true, urgent));
                                    }
                                }
                                result.whenComplete(
                                        (value, failure) -> {
                                            if (result.isCancelled())
                                                loads.forEach(load -> load.cancel(false));
                                        });
                                CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new))
                                        .whenComplete(
                                                (ignored, failure) -> {
                                                    if (failure != null) {
                                                        result.completeExceptionally(
                                                                unwrap(failure));
                                                        return;
                                                    }
                                                    ArclightServer.getMainThreadExecutor()
                                                            .execute(
                                                                    () -> {
                                                                        try {
                                                                            if (result
                                                                                    .isCancelled())
                                                                                return;
                                                                            WorldBridge
                                                                                    currentWorld =
                                                                                            (WorldBridge)
                                                                                                    entity
                                                                                                            .level();
                                                                            if (entity.isRemoved()
                                                                                    || Bukkit
                                                                                                    .getWorld(
                                                                                                            targetWorld
                                                                                                                    .getUID())
                                                                                            != targetWorld
                                                                                    || Bukkit
                                                                                                    .getWorld(
                                                                                                            currentWorld
                                                                                                                    .bridge$getWorld()
                                                                                                                    .getUID())
                                                                                            != currentWorld
                                                                                                    .bridge$getWorld()) {
                                                                                result.complete(
                                                                                        false);
                                                                                return;
                                                                            }
                                                                            result.complete(
                                                                                    craftEntity
                                                                                            .teleport(
                                                                                                    destination,
                                                                                                    cause));
                                                                        } catch (
                                                                                Throwable
                                                                                        throwable) {
                                                                            if (throwable
                                                                                    instanceof
                                                                                    ThreadDeath
                                                                                            threadDeath)
                                                                                throw threadDeath;
                                                                            result
                                                                                    .completeExceptionally(
                                                                                            throwable);
                                                                        }
                                                                    });
                                                });
                            } catch (Throwable throwable) {
                                if (throwable instanceof ThreadDeath threadDeath) throw threadDeath;
                                result.completeExceptionally(throwable);
                            }
                        });
        return result;
    }

    private static Throwable unwrap(Throwable failure) {
        return failure instanceof java.util.concurrent.CompletionException
                        && failure.getCause() != null
                ? failure.getCause()
                : failure;
    }
}
