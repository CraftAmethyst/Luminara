package org.craftamethyst.luminara.common.bridge.core.world.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.weather.LightningStrikeEvent;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;

public interface ServerWorldBridge extends WorldBridge {
    <T extends ParticleOptions> int bridge$sendParticles(
            T type,
            double posX,
            double posY,
            double posZ,
            int particleCount,
            double xOffset,
            double yOffset,
            double zOffset,
            double speed,
            boolean force);

    <T extends ParticleOptions> int bridge$sendParticles(
            java.util.List<net.minecraft.server.level.ServerPlayer> receivers,
            net.minecraft.server.level.ServerPlayer sender,
            T type,
            double posX,
            double posY,
            double posZ,
            int particleCount,
            double xOffset,
            double yOffset,
            double zOffset,
            double speed,
            boolean force);

    void bridge$pushStrikeLightningCause(LightningStrikeEvent.Cause cause);

    void bridge$strikeLightning(LightningBolt entity, LightningStrikeEvent.Cause cause);

    BlockEntity bridge$getTileEntity(BlockPos blockPos);

    boolean bridge$addEntitySerialized(Entity entity, CreatureSpawnEvent.SpawnReason reason);

    boolean bridge$addAllEntities(
            Entity entity, org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason reason);

    boolean bridge$addAllEntitiesSafely(
            Entity entity, org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason reason);

    LevelStorageSource.LevelStorageAccess bridge$getConvertable();

    java.util.UUID bridge$getUUID();

    net.minecraft.world.level.storage.ServerLevelData bridge$getLevelData();
}
