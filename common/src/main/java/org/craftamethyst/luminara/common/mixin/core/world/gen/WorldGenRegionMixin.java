package org.craftamethyst.luminara.common.mixin.core.world.gen;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;

import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin implements WorldBridge {

    @Shadow @Final private ServerLevel level;

    // @formatter:off
    @Shadow
    public abstract boolean addFreshEntity(Entity entityIn);

    // @formatter:on

    public boolean addFreshEntity(Entity entity, CreatureSpawnEvent.SpawnReason reason) {
        return this.addFreshEntity(entity);
    }

    @Override
    public boolean bridge$addEntity(Entity entity, CreatureSpawnEvent.SpawnReason reason) {
        return addFreshEntity(entity, reason);
    }

    @Override
    public void bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason reason) {}

    @Override
    public ServerLevel bridge$getMinecraftWorld() {
        return this.level;
    }

    public CraftWorld bridge$getWorld() {
        return ((WorldBridge) this.level).bridge$getWorld();
    }

    @Override
    public CreatureSpawnEvent.SpawnReason bridge$getAddEntityReason() {
        return CreatureSpawnEvent.SpawnReason.DEFAULT;
    }

    @Override
    public boolean bridge$addPluginChunkTicket(int x, int z, org.bukkit.plugin.Plugin plugin) {
        return ((WorldBridge) this.level).bridge$addPluginChunkTicket(x, z, plugin);
    }

    @Override
    public boolean bridge$removePluginChunkTicket(int x, int z, org.bukkit.plugin.Plugin plugin) {
        return ((WorldBridge) this.level).bridge$removePluginChunkTicket(x, z, plugin);
    }

    @Override
    public void bridge$removePluginChunkTickets(org.bukkit.plugin.Plugin plugin) {
        ((WorldBridge) this.level).bridge$removePluginChunkTickets(plugin);
    }

    @Override
    public java.util.Collection<org.bukkit.plugin.Plugin> bridge$getPluginChunkTickets(
            int x, int z) {
        return ((WorldBridge) this.level).bridge$getPluginChunkTickets(x, z);
    }

    @Override
    public java.util.Map<org.bukkit.plugin.Plugin, java.util.Collection<Long>>
            bridge$getPluginChunkTickets() {
        return ((WorldBridge) this.level).bridge$getPluginChunkTickets();
    }

    @Override
    public void bridge$replenishActivationWakeups() {
        ((WorldBridge) this.level).bridge$replenishActivationWakeups();
    }

    @Override
    public boolean bridge$takeActivationWakeup(org.spigotmc.ActivationRange.ActivationType type) {
        return ((WorldBridge) this.level).bridge$takeActivationWakeup(type);
    }
}
