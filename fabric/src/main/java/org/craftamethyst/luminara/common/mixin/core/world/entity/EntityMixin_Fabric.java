package org.craftamethyst.luminara.common.mixin.core.world.entity;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.PositionImpl;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.entity.CraftEntity;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.spigotmc.event.entity.EntityDismountEvent;
import org.spigotmc.event.entity.EntityMountEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(Entity.class)
public abstract class EntityMixin_Fabric implements EntityBridge, InternalEntityBridge {
    @Shadow protected int boardingCooldown;

    @Shadow public ImmutableList<Entity> passengers;
    @Shadow private Entity vehicle;

    public boolean persist = true;
    public boolean valid;
    public ProjectileSource projectileSource;
    public boolean lastDamageCancelled;

    private boolean generation;
    private CraftEntity bukkitEntity;
    public boolean visibleByDefault = true;
    public boolean freezeLocked;
    public boolean fixedPose;
    @Unique private boolean arclight$updatingSectionStatus;
    public boolean spawnedViaMobSpawner;
    public boolean fromNetherPortal;
    private org.bukkit.util.Vector origin;
    private java.util.UUID originWorld;
    public CreatureSpawnEvent.SpawnReason spawnReason;

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract float getXRot();

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getZ();

    @Shadow
    public abstract net.minecraft.world.level.Level level();

    @Shadow
    public abstract void moveTo(double x, double y, double z, float yaw, float pitch);

    @Shadow
    protected abstract void setLevel(net.minecraft.world.level.Level level);

    @Shadow
    protected abstract void setRot(float yaw, float pitch);

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract boolean isInWater();

    @Shadow
    private boolean isInRain() {
        return false;
    }

    @Shadow
    private boolean isInBubbleColumn() {
        return false;
    }

    @Shadow
    protected abstract SoundEvent getSwimSound();

    @Shadow
    protected abstract SoundEvent getSwimSplashSound();

    @Shadow
    protected abstract SoundEvent getSwimHighSpeedSplashSound();

    @Shadow
    public abstract void setPose(Pose pose);

    @Shadow
    public abstract void setSecondsOnFire(int seconds);

    @Shadow
    public abstract List<Entity> getPassengers();

    @Shadow
    public abstract boolean isPushable();

    @Shadow
    public abstract Entity changeDimension(ServerLevel destination);

    @Shadow
    protected abstract void handleNetherPortal();

    @Shadow
    public abstract void gameEvent(GameEvent event, Entity source);

    @Invoker("unsetRemoved")
    protected abstract void luminara$invokeUnsetRemoved();

    @Override
    public void internal$unsetRemoved() {
        luminara$invokeUnsetRemoved();
    }

    @Override
    public Entity bridge$teleportTo(ServerLevel world, PositionImpl blockPos) {
        Entity teleported = changeDimension(world);
        if (teleported != null) {
            teleported.moveTo(blockPos.x(), blockPos.y(), blockPos.z(), getYRot(), getXRot());
        }
        return teleported;
    }

    @Override
    public void bridge$setOnFire(int ticks, boolean callEvent) {
        if (callEvent) {
            EntityCombustEvent event = new EntityCombustEvent(bridge$getBukkitEntity(), ticks);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }
            ticks = event.getDuration();
        }
        setSecondsOnFire(ticks);
    }

    @Override
    public CraftEntity bridge$getBukkitEntity() {
        return internal$getBukkitEntity();
    }

    @Override
    public void bridge$setBukkitEntity(CraftEntity craftEntity) {
        bukkitEntity = craftEntity;
    }

    @Override
    public CraftEntity internal$getBukkitEntity() {
        if (bukkitEntity == null) {
            bukkitEntity =
                    CraftEntity.getEntity((CraftServer) Bukkit.getServer(), (Entity) (Object) this);
        }
        return bukkitEntity;
    }

    @Override
    public CommandSender bridge$getBukkitSender(CommandSourceStack wrapper) {
        return internal$getBukkitEntity();
    }

    @Override
    public boolean bridge$isPersist() {
        return persist;
    }

    @Override
    public void bridge$setPersist(boolean persist) {
        this.persist = persist;
    }

    @Override
    public boolean bridge$isGeneration() {
        return generation;
    }

    @Override
    public void bridge$setGeneration(boolean generation) {
        this.generation = generation;
    }

    @Override
    public boolean bridge$isValid() {
        return valid;
    }

    @Override
    public void bridge$setValid(boolean valid) {
        this.valid = valid;
    }

    @Override
    public boolean bridge$isUpdatingSectionStatus() {
        return this.arclight$updatingSectionStatus;
    }

    @Override
    public void bridge$setUpdatingSectionStatus(boolean updating) {
        this.arclight$updatingSectionStatus = updating;
    }

    @Override
    public ProjectileSource bridge$getProjectileSource() {
        return projectileSource;
    }

    @Override
    public void bridge$setProjectileSource(ProjectileSource projectileSource) {
        this.projectileSource = projectileSource;
    }

    @Override
    public float bridge$getBukkitYaw() {
        return getYRot();
    }

    @Override
    public boolean bridge$isChunkLoaded() {
        return level().hasChunk((int) Math.floor(getX()) >> 4, (int) Math.floor(getZ()) >> 4);
    }

    @Override
    public boolean bridge$isLastDamageCancelled() {
        return lastDamageCancelled;
    }

    @Override
    public void bridge$setLastDamageCancelled(boolean cancelled) {
        lastDamageCancelled = cancelled;
    }

    @Override
    public void bridge$postTick() {
        if (!((Object) this instanceof ServerPlayer)) {
            handleNetherPortal();
        }
    }

    @Redirect(
            method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;addPassenger(Lnet/minecraft/world/entity/Entity;)V"))
    private void arclight$startRiding(Entity entity, Entity passenger) {
        if (!((EntityBridge) entity).bridge$addPassenger(passenger)) {
            this.vehicle = null;
        }
    }

    @Redirect(
            method = "removeVehicle",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;removePassenger(Lnet/minecraft/world/entity/Entity;)V"))
    private void arclight$stopRiding(Entity entity, Entity passenger) {
        if (!((EntityBridge) entity).bridge$removePassenger(passenger)) {
            this.vehicle = entity;
        }
    }

    @Unique
    private boolean arclight$addPassenger(Entity passenger) {
        Entity self = (Entity) (Object) this;
        if (passenger.getVehicle() != self) {
            throw new IllegalStateException("Use x.startRiding(y), not y.addPassenger(x)");
        }
        Preconditions.checkState(
                !((EntityBridge) passenger).bridge$getPassengers().contains(self),
                "Circular entity riding! %s %s",
                self,
                passenger);

        CraftEntity passengerBukkit = ((EntityBridge) passenger).bridge$getBukkitEntity();
        CraftEntity currentVehicle = (CraftEntity) passengerBukkit.getVehicle();
        Entity originalVehicle = currentVehicle == null ? null : currentVehicle.getHandle();
        CraftEntity vehicleBukkit = ((EntityBridge) self).bridge$getBukkitEntity();
        if (vehicleBukkit instanceof Vehicle
                && passengerBukkit instanceof org.bukkit.entity.LivingEntity) {
            VehicleEnterEvent event =
                    new VehicleEnterEvent((Vehicle) vehicleBukkit, passengerBukkit);
            if (this.valid) {
                Bukkit.getPluginManager().callEvent(event);
            }
            currentVehicle = (CraftEntity) passengerBukkit.getVehicle();
            Entity newVehicle = currentVehicle == null ? null : currentVehicle.getHandle();
            if (event.isCancelled() || newVehicle != originalVehicle) {
                return false;
            }
        }
        EntityMountEvent event = new EntityMountEvent(passengerBukkit, vehicleBukkit);
        if (this.valid) {
            Bukkit.getPluginManager().callEvent(event);
        }
        if (event.isCancelled()) {
            return false;
        }

        if (this.passengers.isEmpty()) {
            this.passengers = ImmutableList.of(passenger);
        } else {
            List<Entity> list = Lists.newArrayList(this.passengers);
            if (!this.level().isClientSide
                    && passenger instanceof Player
                    && !(this.passengers.get(0) instanceof Player)) {
                list.add(0, passenger);
            } else {
                list.add(passenger);
            }
            this.passengers = ImmutableList.copyOf(list);
        }
        this.gameEvent(GameEvent.ENTITY_MOUNT, passenger);
        return true;
    }

    @Unique
    private boolean arclight$removePassenger(Entity passenger) {
        Entity self = (Entity) (Object) this;
        if (passenger.getVehicle() == self) {
            throw new IllegalStateException("Use x.stopRiding(y), not y.removePassenger(x)");
        }

        CraftEntity passengerBukkit = ((EntityBridge) passenger).bridge$getBukkitEntity();
        CraftEntity currentVehicle = (CraftEntity) passengerBukkit.getVehicle();
        Entity originalVehicle = currentVehicle == null ? null : currentVehicle.getHandle();
        CraftEntity vehicleBukkit = ((EntityBridge) self).bridge$getBukkitEntity();
        if (vehicleBukkit instanceof Vehicle
                && passengerBukkit instanceof org.bukkit.entity.LivingEntity) {
            VehicleExitEvent event =
                    new VehicleExitEvent(
                            (Vehicle) vehicleBukkit,
                            (org.bukkit.entity.LivingEntity) passengerBukkit);
            if (this.valid) {
                Bukkit.getPluginManager().callEvent(event);
            }
            currentVehicle = (CraftEntity) passengerBukkit.getVehicle();
            Entity newVehicle = currentVehicle == null ? null : currentVehicle.getHandle();
            if (event.isCancelled() || newVehicle != originalVehicle) {
                return false;
            }
        }
        EntityDismountEvent event = new EntityDismountEvent(passengerBukkit, vehicleBukkit);
        if (this.valid) {
            Bukkit.getPluginManager().callEvent(event);
        }
        if (event.isCancelled()) {
            return false;
        }

        if (this.passengers.size() == 1 && this.passengers.get(0) == passenger) {
            this.passengers = ImmutableList.of();
        } else {
            this.passengers =
                    this.passengers.stream()
                            .filter(entity -> entity != passenger)
                            .collect(ImmutableList.toImmutableList());
        }
        ((EntityMixin_Fabric) (Object) passenger).boardingCooldown = 60;
        this.gameEvent(GameEvent.ENTITY_DISMOUNT, passenger);
        return true;
    }

    @Override
    public boolean bridge$removePassenger(Entity passenger) {
        return arclight$removePassenger(passenger);
    }

    @Override
    public boolean bridge$addPassenger(Entity passenger) {
        return arclight$addPassenger(passenger);
    }

    @Override
    public List<Entity> bridge$getPassengers() {
        return getPassengers();
    }

    @Override
    public void bridge$setRideCooldown(int rideCooldown) {
        boardingCooldown = rideCooldown;
    }

    @Override
    public int bridge$getRideCooldown() {
        return boardingCooldown;
    }

    @Override
    public boolean bridge$canCollideWith(Entity entity) {
        return isPushable();
    }

    @Redirect(
            method = "baseTick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;getTicksFrozen()I"))
    private int luminara$respectFreezeTickLock(Entity entity) {
        return this.freezeLocked ? 0 : entity.getTicksFrozen();
    }

    @Inject(method = "setPose", cancellable = true, at = @At("HEAD"))
    private void luminara$respectFixedPose(Pose pose, CallbackInfo ci) {
        if (this.fixedPose) {
            ci.cancel();
        }
    }

    @Inject(
            method = "saveAsPassenger",
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE_ASSIGN",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;getEncodeId()Ljava/lang/String;"))
    private void luminara$skipSavingNonPersistentEntity(
            CompoundTag compound, CallbackInfoReturnable<Boolean> cir) {
        if (!this.persist) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void luminara$savePaperEntityData(
            CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        if (!this.persist) {
            compound.putBoolean("Bukkit.persist", false);
        }
        if (!this.visibleByDefault) {
            compound.putBoolean("Bukkit.visibleByDefault", false);
        }
        if (this.origin != null) {
            java.util.UUID savedOriginWorld = this.originWorld;
            if (savedOriginWorld == null) {
                savedOriginWorld = ((WorldBridge) this.level()).bridge$getWorld().getUID();
            }
            if (savedOriginWorld != null) {
                compound.putUUID("Paper.OriginWorld", savedOriginWorld);
            }
            net.minecraft.nbt.ListTag originTag = new net.minecraft.nbt.ListTag();
            originTag.add(net.minecraft.nbt.DoubleTag.valueOf(this.origin.getX()));
            originTag.add(net.minecraft.nbt.DoubleTag.valueOf(this.origin.getY()));
            originTag.add(net.minecraft.nbt.DoubleTag.valueOf(this.origin.getZ()));
            compound.put("Paper.Origin", originTag);
        }
        if (this.spawnReason != null) {
            compound.putString("Paper.SpawnReason", this.spawnReason.name());
        }
        if (this.spawnedViaMobSpawner) {
            compound.putBoolean("Paper.FromMobSpawner", true);
        }
        if (this.fromNetherPortal) {
            compound.putBoolean("Paper.FromNetherPortal", true);
        }
        if (this.freezeLocked) {
            compound.putBoolean("Paper.FreezeLock", true);
        }
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void luminara$loadPaperEntityData(CompoundTag compound, CallbackInfo ci) {
        this.persist =
                !compound.contains("Bukkit.persist") || compound.getBoolean("Bukkit.persist");
        this.visibleByDefault =
                !compound.contains("Bukkit.visibleByDefault")
                        || compound.getBoolean("Bukkit.visibleByDefault");
        net.minecraft.nbt.ListTag originTag = compound.getList("Paper.Origin", 6);
        if (!originTag.isEmpty()) {
            this.originWorld =
                    compound.contains("Paper.OriginWorld")
                            ? compound.getUUID("Paper.OriginWorld")
                            : ((WorldBridge) this.level()).bridge$getWorld().getUID();
            this.origin =
                    new org.bukkit.util.Vector(
                            originTag.getDouble(0), originTag.getDouble(1), originTag.getDouble(2));
        }
        this.spawnedViaMobSpawner = compound.getBoolean("Paper.FromMobSpawner");
        this.fromNetherPortal = compound.getBoolean("Paper.FromNetherPortal");
        if (compound.contains("Paper.SpawnReason")) {
            String reasonName = compound.getString("Paper.SpawnReason");
            try {
                this.spawnReason = CreatureSpawnEvent.SpawnReason.valueOf(reasonName);
            } catch (IllegalArgumentException exception) {
                Bukkit.getLogger().severe("Unknown SpawnReason " + reasonName + " for " + this);
            }
        }
        if (this.spawnReason == null) {
            if (this.spawnedViaMobSpawner) {
                this.spawnReason = CreatureSpawnEvent.SpawnReason.SPAWNER;
            } else if ((Object) this instanceof Mob mob
                    && (mob instanceof Animal || mob instanceof AbstractFish)
                    && !mob.removeWhenFarAway(0.0D)
                    && !compound.getBoolean("PersistenceRequired")) {
                this.spawnReason = CreatureSpawnEvent.SpawnReason.NATURAL;
            }
        }
        if (this.spawnReason == null) {
            this.spawnReason = CreatureSpawnEvent.SpawnReason.DEFAULT;
        }
        if (compound.contains("Paper.FreezeLock")) {
            this.freezeLocked = compound.getBoolean("Paper.FreezeLock");
        }
    }

    @Override
    public boolean bridge$isFreezeTickingLocked() {
        return this.freezeLocked;
    }

    @Override
    public void bridge$setFreezeTickingLocked(boolean locked) {
        this.freezeLocked = locked;
    }

    @Override
    public boolean bridge$hasFixedPose() {
        return this.fixedPose;
    }

    @Override
    public void bridge$setFixedPose(boolean fixed) {
        this.fixedPose = fixed;
    }

    @Override
    public boolean bridge$isVisibleByDefault() {
        return this.visibleByDefault;
    }

    @Override
    public void bridge$setVisibleByDefault(boolean visible) {
        this.visibleByDefault = visible;
    }

    @Override
    public org.bukkit.util.Vector bridge$getOriginVector() {
        return this.origin == null ? null : this.origin.clone();
    }

    @Override
    public java.util.UUID bridge$getOriginWorld() {
        return this.originWorld;
    }

    @Override
    public void bridge$setOrigin(Location location) {
        this.origin = location.toVector();
        this.originWorld = location.getWorld().getUID();
    }

    @Override
    public boolean bridge$isFromMobSpawner() {
        return this.spawnedViaMobSpawner;
    }

    @Override
    public void bridge$setFromMobSpawner(boolean spawnedViaMobSpawner) {
        this.spawnedViaMobSpawner = spawnedViaMobSpawner;
    }

    @Override
    public CreatureSpawnEvent.SpawnReason bridge$getSpawnReason() {
        return this.spawnReason;
    }

    @Override
    public void bridge$setSpawnReason(CreatureSpawnEvent.SpawnReason reason) {
        this.spawnReason = reason;
    }

    @Override
    public boolean bridge$isFromNetherPortal() {
        return this.fromNetherPortal;
    }

    @Override
    public void bridge$setFromNetherPortal(boolean fromNetherPortal) {
        this.fromNetherPortal = fromNetherPortal;
    }

    @Override
    public SoundEvent bridge$getSwimSound() {
        return this.getSwimSound();
    }

    @Override
    public SoundEvent bridge$getSwimSplashSound() {
        return this.getSwimSplashSound();
    }

    @Override
    public SoundEvent bridge$getSwimHighSpeedSplashSound() {
        return this.getSwimHighSpeedSplashSound();
    }

    @Override
    public boolean bridge$isUnderWater() {
        return ((Entity) (Object) this).isUnderWater();
    }

    @Override
    public boolean bridge$isInWater() {
        return this.isInWater();
    }

    @Override
    public boolean bridge$isInRain() {
        return this.isInRain();
    }

    @Override
    public boolean bridge$isInBubbleColumn() {
        return this.isInBubbleColumn();
    }

    @Override
    public boolean bridge$isInWaterOrRain() {
        return ((Entity) (Object) this).isInWaterOrRain();
    }

    @Override
    public boolean bridge$isInWaterOrBubbleColumn() {
        return ((Entity) (Object) this).isInWaterOrBubble();
    }

    @Override
    public boolean bridge$isInWaterOrRainOrBubbleColumn() {
        return ((Entity) (Object) this).isInWaterRainOrBubble();
    }

    @Override
    public boolean bridge$isInLava() {
        return ((Entity) (Object) this).isInLava();
    }

    @Override
    public boolean bridge$isTicking() {
        ServerLevel serverLevel = (ServerLevel) this.level();
        long chunkPos =
                ChunkPos.asLong(
                        net.minecraft.util.Mth.floor(this.getX()) >> 4,
                        net.minecraft.util.Mth.floor(this.getZ()) >> 4);
        return serverLevel.getChunkSource().isPositionTicking(chunkPos);
    }

    @Override
    public boolean bridge$spawnAt(
            ServerLevel level,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            CreatureSpawnEvent.SpawnReason reason) {
        this.setLevel(level);
        ((Entity) (Object) this).setPos(x, y, z);
        this.setRot(yaw, pitch);
        this.bridge$setSpawnReason(reason);
        if (reason == CreatureSpawnEvent.SpawnReason.SPAWNER) {
            this.bridge$setFromMobSpawner(true);
        }
        return !this.valid
                && ((WorldBridge) level).bridge$addEntity((Entity) (Object) this, reason);
    }

    @Override
    public AABB bridge$getBoundingBoxAt(double x, double y, double z) {
        return this.getBoundingBox().move(x - this.getX(), y - this.getY(), z - this.getZ());
    }
}
