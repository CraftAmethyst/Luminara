package org.craftamethyst.luminara.common.bridge.core.world;

import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;

import java.util.Set;

public interface ServerEntityBridge {
    void bridge$setTrackedPlayers(Set<ServerPlayerConnection> trackedPlayers);

    Set<ServerPlayerConnection> bridge$getTrackedPlayers();

    Entity bridge$getTrackingEntity();

    boolean bridge$syncPosition();

    boolean bridge$instantSyncPosition();

    boolean bridge$instantSyncMotion();
}
