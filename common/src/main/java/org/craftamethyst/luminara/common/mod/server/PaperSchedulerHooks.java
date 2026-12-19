package org.craftamethyst.luminara.common.mod.server;

import io.papermc.paper.threadedregions.scheduler.FoliaGlobalRegionScheduler;

import net.minecraft.world.entity.Entity;

import org.bukkit.craftbukkit.v.CraftServer;
import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;

public final class PaperSchedulerHooks {
    private PaperSchedulerHooks() {}

    public static void tickGlobalRegionScheduler() {
        CraftServer server = ArclightServer.get();
        ((FoliaGlobalRegionScheduler) server.getGlobalRegionScheduler()).tick();
    }

    public static void tickEntityScheduler(Entity entity) {
        if (!entity.level().isClientSide && !entity.isRemoved()) {
            ((InternalEntityBridge) entity).internal$getBukkitEntity().taskScheduler.executeTick();
        }
    }

    public static void retireEntityScheduler(Entity entity) {
        ((InternalEntityBridge) entity).internal$getBukkitEntity().taskScheduler.retire();
    }
}
