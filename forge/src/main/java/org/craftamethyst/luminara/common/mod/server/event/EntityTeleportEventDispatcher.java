package org.craftamethyst.luminara.common.mod.server.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v.entity.CraftEntity;
import org.bukkit.craftbukkit.v.entity.CraftPlayer;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;

public class EntityTeleportEventDispatcher {

    @SubscribeEvent(receiveCanceled = true)
    public void onTeleport(net.minecraftforge.event.entity.EntityTeleportEvent.EnderEntity event) {
        if (event.getEntity() instanceof ServerPlayer) {
            CraftPlayer player =
                    ((ServerPlayerEntityBridge) event.getEntity()).bridge$getBukkitEntity();
            PlayerTeleportEvent bukkitEvent =
                    new PlayerTeleportEvent(
                            player,
                            player.getLocation(),
                            new Location(
                                    player.getWorld(),
                                    event.getTargetX(),
                                    event.getTargetY(),
                                    event.getTargetZ()),
                            PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
            Bukkit.getPluginManager().callEvent(bukkitEvent);
            event.setCanceled(bukkitEvent.isCancelled());
            Location to = bukkitEvent.getTo();
            if (to == null) {
                event.setCanceled(true);
                return;
            }
            if (!to.getWorld().equals(player.getWorld())) {
                event.setCanceled(true);
                return;
            }
            event.setTargetX(to.getX());
            event.setTargetY(to.getY());
            event.setTargetZ(to.getZ());
        } else {
            CraftEntity entity = ((EntityBridge) event.getEntity()).bridge$getBukkitEntity();
            EntityTeleportEvent bukkitEvent =
                    new EntityTeleportEvent(
                            entity,
                            entity.getLocation(),
                            new Location(
                                    entity.getWorld(),
                                    event.getTargetX(),
                                    event.getTargetY(),
                                    event.getTargetZ()));
            Bukkit.getPluginManager().callEvent(bukkitEvent);
            event.setCanceled(bukkitEvent.isCancelled());
            Location to = bukkitEvent.getTo();
            if (to == null) {
                event.setCanceled(true);
                return;
            }
            if (!to.getWorld().equals(entity.getWorld())) {
                event.setCanceled(true);
                return;
            }
            event.setTargetX(to.getX());
            event.setTargetY(to.getY());
            event.setTargetZ(to.getZ());
        }
    }
}
