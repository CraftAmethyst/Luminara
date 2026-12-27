package org.craftamethyst.luminara.common.bridge.core.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import org.bukkit.Location;
import org.bukkit.craftbukkit.v.entity.CraftPlayer;
import org.bukkit.event.player.PlayerSpawnChangeEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Optional;

public interface ServerPlayerEntityBridge extends PlayerEntityBridge {
    @Override
    CraftPlayer bridge$getBukkitEntity();

    void bridge$pushChangeDimensionCause(PlayerTeleportEvent.TeleportCause cause);

    void bridge$pushChangeSpawnCause(PlayerSpawnChangeEvent.Cause cause);

    Optional<PlayerTeleportEvent.TeleportCause> bridge$getTeleportCause();

    BlockPos bridge$getSpawnPoint(ServerLevel world);

    boolean bridge$isMovementBlocked();

    void bridge$setCompassTarget(Location location);

    boolean bridge$isJoining();

    void bridge$reset();

    default void bridge$unsetRemoved() {}

    Entity bridge$changeDimension(ServerLevel world, PlayerTeleportEvent.TeleportCause cause);

    default Entity bridge$changeDimensionAfterTeleportEvent(
            ServerLevel world, PlayerTeleportEvent.TeleportCause cause) {
        bridge$pushChangeDimensionCause(cause);
        return ((net.minecraft.server.level.ServerPlayer) this).changeDimension(world);
    }

    default boolean bridge$teleportAfterEvent(
            ServerLevel world,
            Location destination,
            java.util.Set<net.minecraft.world.entity.RelativeMovement> relativeArguments,
            PlayerTeleportEvent.TeleportCause cause) {
        net.minecraft.server.level.ServerPlayer player =
                (net.minecraft.server.level.ServerPlayer) this;
        org.bukkit.World fromWorld = bridge$getBukkitEntity().getWorld();
        if (!player.teleportTo(
                world,
                destination.getX(),
                destination.getY(),
                destination.getZ(),
                relativeArguments,
                destination.getYaw(),
                destination.getPitch())) {
            return false;
        }
        if (fromWorld != destination.getWorld()) {
            org.bukkit.Bukkit.getPluginManager()
                    .callEvent(
                            new org.bukkit.event.player.PlayerChangedWorldEvent(
                                    bridge$getBukkitEntity(), fromWorld));
        }
        return true;
    }

    boolean bridge$initialized();

    boolean bridge$isTrackerDirty();

    void bridge$setTrackerDirty(boolean flag);

    void bridge$sendActionBar(net.kyori.adventure.text.Component message);

    void bridge$sendTitle(net.kyori.adventure.title.Title title);

    int bridge$getPing();

    void bridge$updateCommands();
}
