package org.craftamethyst.luminara.common.bridge.core.entity;

import net.minecraft.core.PositionImpl;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import org.bukkit.Location;
import org.bukkit.craftbukkit.v.entity.CraftEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;
import org.craftamethyst.luminara.common.bridge.core.command.ICommandSourceBridge;

import java.util.List;
import java.util.UUID;

public interface EntityBridge extends ICommandSourceBridge {
    Entity bridge$teleportTo(ServerLevel world, PositionImpl blockPos);

    void bridge$setOnFire(int tick, boolean callEvent);

    CraftEntity bridge$getBukkitEntity();

    void bridge$setBukkitEntity(CraftEntity craftEntity);

    boolean bridge$isPersist();

    void bridge$setPersist(boolean persist);

    boolean bridge$isGeneration();

    void bridge$setGeneration(boolean generation);

    boolean bridge$isValid();

    void bridge$setValid(boolean valid);

    boolean bridge$isUpdatingSectionStatus();

    void bridge$setUpdatingSectionStatus(boolean updating);

    ProjectileSource bridge$getProjectileSource();

    void bridge$setProjectileSource(ProjectileSource projectileSource);

    float bridge$getBukkitYaw();

    boolean bridge$isChunkLoaded();

    boolean bridge$isLastDamageCancelled();

    void bridge$setLastDamageCancelled(boolean cancelled);

    void bridge$postTick();

    boolean bridge$removePassenger(Entity passenger);

    boolean bridge$addPassenger(Entity entity);

    List<Entity> bridge$getPassengers();

    void bridge$setRideCooldown(int rideCooldown);

    int bridge$getRideCooldown();

    boolean bridge$canCollideWith(Entity entity);

    boolean bridge$isFreezeTickingLocked();

    void bridge$setFreezeTickingLocked(boolean locked);

    boolean bridge$hasFixedPose();

    void bridge$setFixedPose(boolean fixed);

    boolean bridge$isVisibleByDefault();

    void bridge$setVisibleByDefault(boolean visible);

    Vector bridge$getOriginVector();

    UUID bridge$getOriginWorld();

    void bridge$setOrigin(Location location);

    boolean bridge$isFromMobSpawner();

    void bridge$setFromMobSpawner(boolean spawnedViaMobSpawner);

    CreatureSpawnEvent.SpawnReason bridge$getSpawnReason();

    void bridge$setSpawnReason(CreatureSpawnEvent.SpawnReason reason);

    boolean bridge$isFromNetherPortal();

    void bridge$setFromNetherPortal(boolean fromNetherPortal);

    SoundEvent bridge$getSwimSound();

    SoundEvent bridge$getSwimSplashSound();

    SoundEvent bridge$getSwimHighSpeedSplashSound();

    boolean bridge$isUnderWater();

    boolean bridge$isInWater();

    boolean bridge$isInRain();

    boolean bridge$isInBubbleColumn();

    boolean bridge$isInWaterOrRain();

    boolean bridge$isInWaterOrBubbleColumn();

    boolean bridge$isInWaterOrRainOrBubbleColumn();

    boolean bridge$isInLava();

    boolean bridge$isTicking();

    boolean bridge$spawnAt(
            ServerLevel level,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            CreatureSpawnEvent.SpawnReason reason);

    AABB bridge$getBoundingBoxAt(double x, double y, double z);
}
