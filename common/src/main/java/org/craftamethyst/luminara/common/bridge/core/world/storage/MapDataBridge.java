package org.craftamethyst.luminara.common.bridge.core.world.storage;

import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import org.bukkit.craftbukkit.v.map.CraftMapView;

import java.util.List;

public interface MapDataBridge {
    CraftMapView bridge$getMapView();

    void bridge$setId(String id);

    String bridge$getId();

    java.util.UUID bridge$getUniqueId();

    void bridge$setUniqueId(java.util.UUID uniqueId);

    List<MapItemSavedData.HoldingPlayer> bridge$getCarriedBy();
}
