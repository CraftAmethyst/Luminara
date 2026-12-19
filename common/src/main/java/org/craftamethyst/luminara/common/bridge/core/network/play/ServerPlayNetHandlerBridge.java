package org.craftamethyst.luminara.common.bridge.core.network.play;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.RelativeMovement;

import org.bukkit.Location;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Set;

public interface ServerPlayNetHandlerBridge {
    void bridge$pushTeleportCause(PlayerTeleportEvent.TeleportCause cause);

    void bridge$disconnect(String str);

    void bridge$disconnect(Component reason, org.bukkit.event.player.PlayerKickEvent.Cause cause);

    void bridge$teleport(Location dest);

    void bridge$teleport(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Set<RelativeMovement> relativeSet,
            PlayerTeleportEvent.TeleportCause cause);

    void bridge$internalTeleport(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Set<RelativeMovement> relativeSet);

    boolean bridge$processedDisconnect();

    boolean bridge$isDisconnected();

    int bridge$getLatency();

    boolean bridge$isChatMessageIllegal(String message);

    java.net.SocketAddress bridge$getRemoteAddress();

    String bridge$getClientBrandName();
}
