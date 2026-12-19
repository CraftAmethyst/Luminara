package org.craftamethyst.luminara.common.mixin.core.world.level.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.portal.PortalInfo;

import org.bukkit.craftbukkit.v.event.CraftPortalEvent;
import org.craftamethyst.luminara.common.bridge.core.block.PortalInfoBridge;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PortalInfo.class)
public class PortalInfoMixin implements PortalInfoBridge {

    public ServerLevel world;
    public CraftPortalEvent portalEventInfo;

    @Override
    public void bridge$setPortalEventInfo(CraftPortalEvent event) {
        this.portalEventInfo = event;
    }

    @Override
    public CraftPortalEvent bridge$getPortalEventInfo() {
        return this.portalEventInfo;
    }

    @Override
    public void bridge$setWorld(ServerLevel world) {
        this.world = world;
    }

    @Override
    public ServerLevel bridge$getWorld() {
        return this.world;
    }
}
