package org.craftamethyst.luminara.common.mixin.core.server.network;

import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v.entity.CraftPlayer;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.network.play.ServerPlayNetHandlerBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayNetHandlerMixin_Fabric implements ServerPlayNetHandlerBridge {
    @Shadow public ServerPlayer player;

    @Shadow @Final public Connection connection;

    @Unique public boolean processedDisconnect;

    @Shadow
    public abstract void disconnect(Component reason);

    @Shadow private Vec3 awaitingPositionFromClient;

    @Shadow private int tickCount;

    @Shadow private int awaitingTeleportTime;

    @Shadow private int awaitingTeleport;

    private void internalTeleport(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Set<RelativeMovement> relativeSet) {
        if (Float.isNaN(yaw)) {
            yaw = 0.0f;
        }
        if (Float.isNaN(pitch)) {
            pitch = 0.0f;
        }
        double relativeX = relativeSet.contains(RelativeMovement.X) ? this.player.getX() : 0.0;
        double relativeY = relativeSet.contains(RelativeMovement.Y) ? this.player.getY() : 0.0;
        double relativeZ = relativeSet.contains(RelativeMovement.Z) ? this.player.getZ() : 0.0;
        float relativeYaw =
                relativeSet.contains(RelativeMovement.Y_ROT) ? this.player.getYRot() : 0.0f;
        float relativePitch =
                relativeSet.contains(RelativeMovement.X_ROT) ? this.player.getXRot() : 0.0f;
        this.awaitingPositionFromClient = new Vec3(x, y, z);
        if (++this.awaitingTeleport == Integer.MAX_VALUE) {
            this.awaitingTeleport = 0;
        }
        this.awaitingTeleportTime = this.tickCount;
        this.player.absMoveTo(x, y, z, yaw, pitch);
        this.connection.send(
                new ClientboundPlayerPositionPacket(
                        x - relativeX,
                        y - relativeY,
                        z - relativeZ,
                        yaw - relativeYaw,
                        pitch - relativePitch,
                        relativeSet,
                        this.awaitingTeleport));
    }

    @Unique private PlayerTeleportEvent.TeleportCause arclight$cause;

    @Override
    public void bridge$pushTeleportCause(PlayerTeleportEvent.TeleportCause cause) {
        this.arclight$cause = cause;
    }

    @Override
    public void bridge$disconnect(String reason) {
        this.bridge$disconnect(
                Component.literal(reason),
                org.bukkit.event.player.PlayerKickEvent.Cause.UNKNOWN);
    }

    @Override
    public void bridge$disconnect(
            Component reason, org.bukkit.event.player.PlayerKickEvent.Cause cause) {
        if (this.processedDisconnect) {
            return;
        }
        this.processedDisconnect = true;
        var event =
                new org.bukkit.event.player.PlayerKickEvent(
                        ((ServerPlayerEntityBridge) this.player).bridge$getBukkitEntity(),
                        io.papermc.paper.adventure.PaperAdventure.asAdventure(reason),
                        net.kyori.adventure.text.Component.text(
                                this.player.getScoreboardName() + " left the game.",
                                net.kyori.adventure.text.format.NamedTextColor.YELLOW),
                        cause);
        if (org.craftamethyst.luminara.common.mod.server.ArclightServer.getMinecraftServer()
                .isRunning()) {
            Bukkit.getPluginManager().callEvent(event);
        }
        if (event.isCancelled()) {
            this.processedDisconnect = false;
            return;
        }
        org.craftamethyst.luminara.common.mod.util.ArclightCaptures.captureQuitMessage(
                event.getLeaveMessage());
        this.disconnect(io.papermc.paper.adventure.PaperAdventure.asVanilla(event.reason()));
    }

    @Override
    public void bridge$teleport(Location dest) {
        this.internalTeleport(
                dest.getX(),
                dest.getY(),
                dest.getZ(),
                dest.getYaw(),
                dest.getPitch(),
                Collections.emptySet());
    }

    @Override
    public void bridge$internalTeleport(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Set<RelativeMovement> relativeSet) {
        this.internalTeleport(x, y, z, yaw, pitch, relativeSet);
    }

    @Override
    public void bridge$teleport(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Set<RelativeMovement> relativeSet,
            PlayerTeleportEvent.TeleportCause cause) {
        this.arclight$cause = cause;
        this.teleport(x, y, z, yaw, pitch, relativeSet);
    }

    /**
     * @author CrystalWinter666
     */
    @Overwrite
    public void teleport(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Set<RelativeMovement> relativeSet) {
        PlayerTeleportEvent.TeleportCause cause =
                this.arclight$cause == null
                        ? PlayerTeleportEvent.TeleportCause.UNKNOWN
                        : this.arclight$cause;
        this.arclight$cause = null;

        CraftPlayer player = ((ServerPlayerEntityBridge) this.player).bridge$getBukkitEntity();
        Location from = player.getLocation();
        Location to = new Location(player.getWorld(), x, y, z, yaw, pitch);
        if (!from.equals(to)) {
            Set<io.papermc.paper.entity.TeleportFlag.Relative> relativeFlags =
                    EnumSet.noneOf(io.papermc.paper.entity.TeleportFlag.Relative.class);
            for (RelativeMovement movement : relativeSet) {
                relativeFlags.add(
                        switch (movement) {
                            case X -> io.papermc.paper.entity.TeleportFlag.Relative.X;
                            case Y -> io.papermc.paper.entity.TeleportFlag.Relative.Y;
                            case Z -> io.papermc.paper.entity.TeleportFlag.Relative.Z;
                            case X_ROT -> io.papermc.paper.entity.TeleportFlag.Relative.PITCH;
                            case Y_ROT -> io.papermc.paper.entity.TeleportFlag.Relative.YAW;
                        });
            }
            PlayerTeleportEvent event =
                    new PlayerTeleportEvent(
                            player, from.clone(), to.clone(), cause, Set.copyOf(relativeFlags));
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled() || !to.equals(event.getTo())) {
                to = event.isCancelled() ? event.getFrom() : event.getTo();
                x = to.getX();
                y = to.getY();
                z = to.getZ();
                yaw = to.getYaw();
                pitch = to.getPitch();
                relativeSet = Collections.emptySet();
            }
        }

        if (to.getWorld() != from.getWorld()) {
            this.player.teleportTo(
                    ((CraftWorld) to.getWorld()).getHandle(),
                    to.getX(),
                    to.getY(),
                    to.getZ(),
                    Collections.emptySet(),
                    to.getYaw(),
                    to.getPitch());
            return;
        }

        if (Float.isNaN(yaw)) yaw = 0.0f;
        if (Float.isNaN(pitch)) pitch = 0.0f;
        this.internalTeleport(x, y, z, yaw, pitch, relativeSet);
    }

    @Override
    public boolean bridge$processedDisconnect() {
        return this.processedDisconnect;
    }

    @Override
    public boolean bridge$isDisconnected() {
        return !((ServerPlayerEntityBridge) this.player).bridge$isJoining()
                && !this.connection.isConnected();
    }

    @Override
    public int bridge$getLatency() {
        return this.player.latency;
    }
}
