package org.craftamethyst.luminara.common.mixin.core.world.entity;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;

import net.minecraft.BlockUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.PositionImpl;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import net.minecraftforge.common.ForgeHooks;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.block.CraftBlock;
import org.bukkit.craftbukkit.v.entity.CraftEntity;
import org.bukkit.craftbukkit.v.entity.CraftPlayer;
import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.craftbukkit.v.event.CraftPortalEvent;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleBlockCollisionEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.plugin.PluginManager;
import org.bukkit.projectiles.ProjectileSource;
import org.craftamethyst.luminara.common.bridge.core.block.PortalInfoBridge;
import org.craftamethyst.luminara.common.bridge.core.command.ICommandSourceBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.LivingEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.network.datasync.SynchedEntityDataBridge;
import org.craftamethyst.luminara.common.bridge.core.world.TeleporterBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.mod.server.BukkitRegistry;
import org.craftamethyst.luminara.common.mod.util.ArclightCaptures;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.*;

import javax.annotation.Nullable;

@SuppressWarnings("ConstantConditions")
@Mixin(Entity.class)
public abstract class EntityMixin
        implements InternalEntityBridge, EntityBridge, ICommandSourceBridge {

    private static final int CURRENT_LEVEL = 2;

    @Shadow @Final private static EntityDataAccessor<Integer> DATA_AIR_SUPPLY_ID;

    @Shadow public int remainingFireTicks;

    @Shadow public boolean horizontalCollision;

    @Shadow public int tickCount;

    @Shadow public int invulnerableTime;

    @Shadow public float fallDistance;

    @Shadow public float walkDist;

    @Shadow public float walkDistO;

    @Shadow public double xo;

    @Shadow public double yo;

    @Shadow public double zo;

    @Shadow public float yRotO;

    @Shadow public ImmutableList<Entity> passengers;

    @Shadow
    protected abstract void setLevel(Level level);

    public boolean persist = true;
    public boolean generation;
    public boolean valid;
    public org.bukkit.projectiles.ProjectileSource projectileSource; // For projectiles only
    public boolean lastDamageCancelled; // SPIGOT-949
    public boolean persistentInvisibility = false;
    public BlockPos lastLavaContact;
    public int maxAirTicks = getDefaultMaxAirSupply();
    public boolean visibleByDefault = true;
    public boolean freezeLocked;
    public boolean fixedPose;
    public boolean spawnedViaMobSpawner;
    public boolean fromNetherPortal;
    private org.bukkit.util.Vector origin;
    @Unique private boolean arclight$updatingSectionStatus;
    private UUID originWorld;
    public CreatureSpawnEvent.SpawnReason spawnReason;

    @Shadow protected int boardingCooldown;

    @Shadow @Final protected SynchedEntityData entityData;

    @Shadow @Final protected RandomSource random;

    @Shadow protected boolean onGround;

    @Shadow protected UUID uuid;

    @Shadow protected BlockPos portalEntrancePos;

    @Shadow protected boolean firstTick;

    // @formatter:off
    @Shadow private float yRot;

    @Shadow private float xRot;

    @Shadow private Entity vehicle;

    private CraftEntity bukkitEntity;
    private transient PositionImpl arclight$tpPos;

    private static boolean isLevelAtLeast(CompoundTag tag, int level) {
        return tag.contains("Bukkit.updateLevel") && tag.getInt("Bukkit.updateLevel") >= level;
    }

    private void luminara$savePaperEntityData(CompoundTag compound) {
        if (this.origin != null) {
            UUID savedOriginWorld = this.originWorld;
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

    private void luminara$loadPaperEntityData(CompoundTag compound) {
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
                    && (mob instanceof net.minecraft.world.entity.animal.Animal
                            || mob instanceof net.minecraft.world.entity.animal.AbstractFish)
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

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract void setYRot(float p_146923_);

    @Shadow
    public abstract float getXRot();

    @Shadow
    public abstract void setXRot(float p_146927_);

    @Shadow
    public abstract Pose getPose();

    @Shadow
    public abstract String getScoreboardName();

    @Shadow
    protected abstract void handleNetherPortal();

    @Shadow
    public abstract boolean fireImmune();

    @Shadow
    public abstract boolean hurt(DamageSource source, float amount);

    @Shadow
    public abstract void setSecondsOnFire(int seconds);

    @Shadow
    protected abstract Vec3 collide(Vec3 vec);

    @Shadow
    public abstract boolean isSwimming();

    @Shadow
    public abstract boolean isAlive();

    @Shadow
    public abstract void unRide();

    @Shadow
    @Nullable
    public abstract MinecraftServer getServer();

    @Shadow
    public abstract Vec3 getDeltaMovement();

    @Shadow
    public abstract void setDeltaMovement(Vec3 motionIn);

    @Shadow
    public abstract EntityType<?> getType();

    @Shadow
    public abstract float getBbWidth();

    @Shadow
    public abstract float getBbHeight();

    @Shadow
    public abstract boolean isInvisible();

    @Shadow
    public abstract void setInvisible(boolean invisible);

    @Shadow
    public abstract boolean isInvulnerableTo(DamageSource source);

    @Shadow
    public abstract void playSound(SoundEvent soundIn, float volume, float pitch);

    @Shadow
    public abstract void teleportTo(double x, double y, double z);

    @Shadow
    @Nullable
    public abstract ItemEntity spawnAtLocation(ItemStack stack);

    @Shadow
    public abstract SynchedEntityData getEntityData();

    @Shadow
    public void tick() {}

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow(remap = false)
    public abstract Collection<ItemEntity> captureDrops();

    @Shadow(remap = false)
    public abstract Collection<ItemEntity> captureDrops(Collection<ItemEntity> value);

    @Shadow
    public abstract BlockPos blockPosition();

    @Shadow
    public abstract boolean isInWater();

    @Shadow
    public abstract boolean isPassenger();

    @Shadow
    public abstract boolean isSprinting();

    @Shadow
    public abstract boolean isAlliedTo(Entity entityIn);

    @Shadow
    public abstract double distanceToSqr(Entity entityIn);

    @Shadow
    protected abstract void markHurt();

    @Shadow
    public abstract void ejectPassengers();

    @Shadow
    public abstract boolean hasCustomName();

    @Shadow
    public abstract void setPos(double x, double y, double z);

    @Shadow
    protected abstract void setRot(float yaw, float pitch);

    @Shadow
    public abstract boolean isNoGravity();

    @Shadow
    protected abstract void checkInsideBlocks();

    @Shadow
    public abstract boolean isVehicle();

    @Shadow
    public abstract boolean hasPassenger(Entity entityIn);

    @Shadow
    public abstract void setDeltaMovement(double x, double y, double z);

    @Shadow
    public abstract void move(MoverType typeIn, Vec3 pos);

    @Shadow
    @Nullable
    public abstract Entity getVehicle();

    @Shadow
    @Nullable
    public abstract Team getTeam();

    @Shadow
    public abstract void clearFire();

    @Shadow
    public abstract void setSharedFlag(int flag, boolean set);

    @Shadow
    public abstract void moveTo(double x, double y, double z, float yaw, float pitch);

    @Shadow
    public abstract int getId();

    @Shadow
    @Nullable
    public abstract Component getCustomName();

    @Shadow
    public abstract void doEnchantDamageEffects(LivingEntity entityLivingBaseIn, Entity entityIn);

    @Shadow
    @Nullable
    public abstract Entity changeDimension(ServerLevel world);

    @Shadow
    public abstract boolean isPassengerOfSameVehicle(Entity entityIn);

    @Shadow
    public abstract boolean isInvulnerable();

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getZ();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getEyeY();

    @Shadow
    public abstract Vec3 position();

    @Shadow(remap = false)
    public abstract void revive();

    @Shadow
    public abstract boolean isPushable();

    @Shadow
    protected abstract void removeAfterChangingDimensions();

    @Shadow
    protected abstract Vec3 getRelativePortalPosition(
            Direction.Axis axis, BlockUtil.FoundRectangle result);

    @Shadow
    public abstract EntityDimensions getDimensions(Pose poseIn);

    @Shadow
    protected abstract boolean updateInWaterStateAndDoFluidPushing();

    @Shadow
    public abstract boolean isInLava();

    @Shadow
    public abstract void lavaHurt();

    @Shadow
    public abstract boolean isSilent();

    @Shadow
    public abstract boolean isRemoved();

    @Shadow
    public void remove(Entity.RemovalReason p_146834_) {}

    @Shadow
    public abstract void discard();

    @Shadow
    protected abstract void unsetRemoved();

    @Shadow
    public abstract double getY(double p_20228_);

    @Shadow
    public abstract void gameEvent(
            GameEvent p_146853_, @org.jetbrains.annotations.Nullable Entity p_146854_);

    @Shadow
    public abstract void setTicksFrozen(int p_146918_);

    @Shadow
    public abstract void setSharedFlagOnFire(boolean p_146869_);

    @Shadow
    public abstract int getMaxAirSupply();

    // @formatter:on

    @Shadow
    public abstract int getAirSupply();

    @Shadow
    public abstract void gameEvent(GameEvent p_146851_);

    @Shadow
    protected abstract SoundEvent getSwimSound();

    @Shadow
    protected abstract SoundEvent getSwimSplashSound();

    @Shadow
    protected abstract SoundEvent getSwimHighSpeedSplashSound();

    @Shadow
    private boolean isInRain() {
        return false;
    }

    @Shadow
    private boolean isInBubbleColumn() {
        return false;
    }

    @Shadow
    public abstract boolean isShiftKeyDown();

    @Shadow
    public abstract DamageSources damageSources();

    @Shadow
    @Nullable
    public abstract Entity getFirstPassenger();

    @Shadow
    public abstract boolean teleportTo(
            ServerLevel p_265257_,
            double p_265407_,
            double p_265727_,
            double p_265410_,
            Set<RelativeMovement> p_265083_,
            float p_265573_,
            float p_265094_);

    @Shadow
    public abstract boolean isSpectator();

    @Shadow
    public abstract SoundSource getSoundSource();

    @Shadow
    public abstract int getPortalCooldown();

    @Shadow
    public abstract void checkBelowWorld();

    public CraftEntity getBukkitEntity() {
        return internal$getBukkitEntity();
    }

    @Override
    public CommandSender bridge$getBukkitSender(CommandSourceStack wrapper) {
        return internal$getBukkitEntity();
    }

    @Override
    public CraftEntity bridge$getBukkitEntity() {
        return internal$getBukkitEntity();
    }

    @Override
    public void bridge$setBukkitEntity(CraftEntity bukkitEntity) {
        this.bukkitEntity = bukkitEntity;
    }

    @Override
    public CraftEntity internal$getBukkitEntity() {
        if (bukkitEntity == null) {
            bukkitEntity =
                    CraftEntity.getEntity((CraftServer) Bukkit.getServer(), (Entity) (Object) this);
        }
        return bukkitEntity;
    }

    public float getBukkitYaw() {
        return getYRot();
    }

    @Override
    public float bridge$getBukkitYaw() {
        return getBukkitYaw();
    }

    public boolean isChunkLoaded() {
        return level().hasChunk((int) Math.floor(getX()) >> 4, (int) Math.floor(getZ()) >> 4);
    }

    @Override
    public boolean bridge$isChunkLoaded() {
        return isChunkLoaded();
    }

    public int getDefaultMaxAirSupply() {
        return Entity.TOTAL_AIR_SUPPLY;
    }

    public SoundEvent getSwimSound0() {
        return getSwimSound();
    }

    public SoundEvent getSwimSplashSound0() {
        return getSwimSplashSound();
    }

    public SoundEvent getSwimHighSpeedSplashSound0() {
        return getSwimHighSpeedSplashSound();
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
    public UUID bridge$getOriginWorld() {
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
                net.minecraft.world.level.ChunkPos.asLong(
                        Mth.floor(this.getX()) >> 4, Mth.floor(this.getZ()) >> 4);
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

    @Inject(method = "getMaxAirSupply", cancellable = true, at = @At("RETURN"))
    private void arclight$useBukkitMaxAir(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(this.maxAirTicks);
    }

    @Inject(
            method = "setPose",
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/syncher/SynchedEntityData;set(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;)V"))
    public void arclight$setPose$EntityPoseChangeEvent(Pose poseIn, CallbackInfo callbackInfo) {
        if (poseIn == this.getPose()) {
            callbackInfo.cancel();
            return;
        }
        EntityPoseChangeEvent event =
                new EntityPoseChangeEvent(
                        this.internal$getBukkitEntity(), BukkitRegistry.toBukkitPose(poseIn));
        if (this.valid) {
            Bukkit.getPluginManager().callEvent(event);
        }
    }

    @Inject(method = "setRot", cancellable = true, at = @At(value = "HEAD"))
    public void arclight$infCheck(float yaw, float pitch, CallbackInfo ci) {
        // CraftBukkit start - yaw was sometimes set to NaN, so we need to set it back to 0
        if (Float.isNaN(yaw)) {
            this.yRot = 0;
            ci.cancel();
        }

        if (yaw == Float.POSITIVE_INFINITY || yaw == Float.NEGATIVE_INFINITY) {
            if ((Object) this instanceof Player) {
                Bukkit.getLogger()
                        .warning(
                                this.getScoreboardName()
                                        + " was caught trying to crash the server with an invalid"
                                        + " yaw");
                ((CraftPlayer) this.getBukkitEntity())
                        .kickPlayer("Infinite yaw (Are you hacking?)");
            }
            this.yRot = 0;
            ci.cancel();
        }

        // pitch was sometimes set to NaN, so we need to set it back to 0
        if (Float.isNaN(pitch)) {
            this.xRot = 0;
            ci.cancel();
        }

        if (pitch == Float.POSITIVE_INFINITY || pitch == Float.NEGATIVE_INFINITY) {
            if ((Object) this instanceof Player) {
                Bukkit.getLogger()
                        .warning(
                                this.getScoreboardName()
                                        + " was caught trying to crash the server with an invalid"
                                        + " pitch");
                ((CraftPlayer) this.getBukkitEntity())
                        .kickPlayer("Infinite pitch (Are you hacking?)");
            }
            this.xRot = 0;
            ci.cancel();
        }
        // CraftBukkit end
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

    public boolean isValid() {
        return valid;
    }

    @Override
    public boolean bridge$isValid() {
        return isValid();
    }

    @Override
    public void bridge$setValid(boolean valid) {
        this.valid = valid;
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
    public boolean bridge$isUpdatingSectionStatus() {
        return this.arclight$updatingSectionStatus;
    }

    @Override
    public void bridge$setUpdatingSectionStatus(boolean updating) {
        this.arclight$updatingSectionStatus = updating;
    }

    @Override
    public boolean bridge$isLastDamageCancelled() {
        return lastDamageCancelled;
    }

    @Override
    public void bridge$setLastDamageCancelled(boolean cancelled) {
        this.lastDamageCancelled = cancelled;
    }

    public void postTick() {
        // No clean way to break out of ticking once the entity has been copied to a new world, so
        // instead we move the portalling later in the tick cycle
        if (!((Object) this instanceof ServerPlayer)) {
            this.handleNetherPortal();
        }
    }

    @Override
    public void bridge$postTick() {
        postTick();
    }

    @Redirect(
            method = "baseTick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;handleNetherPortal()V"))
    public void arclight$baseTick$moveToPostTick(Entity entity) {
        if ((Object) this instanceof ServerPlayer)
            this.handleNetherPortal(); // CraftBukkit - // Moved up to postTick
    }

    @Redirect(
            method = "updateFluidHeightAndDoFluidPushing(Ljava/util/function/Predicate;)V",
            remap = false,
            at =
                    @At(
                            value = "INVOKE",
                            remap = true,
                            target =
                                    "Lnet/minecraft/world/level/material/FluidState;getFlow(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 arclight$setLava(FluidState instance, BlockGetter level, BlockPos pos) {
        if (instance.getType().is(FluidTags.LAVA)) {
            lastLavaContact = pos.immutable();
        }
        return instance.getFlow(level, pos);
    }

    @Redirect(
            method = "baseTick",
            at =
                    @At(
                            value = "INVOKE",
                            ordinal = 1,
                            target = "Lnet/minecraft/world/entity/Entity;isInLava()Z"))
    private boolean arclight$resetLava(Entity instance) {
        var ret = instance.isInLava();
        if (!ret) {
            this.lastLavaContact = null;
        }
        return ret;
    }

    @Redirect(
            method = "lavaHurt",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;setSecondsOnFire(I)V"))
    public void arclight$setOnFireFromLava$bukkitEvent(Entity entity, int seconds) {
        var damager = lastLavaContact == null ? null : CraftBlock.at(level(), lastLavaContact);
        CraftEventFactory.blockDamage = damager;
        if ((Object) this instanceof LivingEntity && remainingFireTicks <= 0) {
            var damagee = this.getBukkitEntity();
            EntityCombustEvent combustEvent = new EntityCombustByBlockEvent(damager, damagee, 15);
            Bukkit.getPluginManager().callEvent(combustEvent);

            if (!combustEvent.isCancelled()) {
                this.setSecondsOnFire(combustEvent.getDuration());
            }
        } else {
            // This will be called every single tick the entity is in lava, so don't throw an event
            this.setSecondsOnFire(15);
        }
    }

    @Inject(method = "lavaHurt", at = @At("RETURN"))
    private void arclight$resetBlockDamage(CallbackInfo ci) {
        CraftEventFactory.blockDamage = null;
    }

    public void setSecondsOnFire(int seconds, boolean callEvent) {
        if (callEvent) {
            EntityCombustEvent event = new EntityCombustEvent(this.getBukkitEntity(), seconds);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }
            seconds = event.getDuration();
        }
        this.setSecondsOnFire(seconds);
    }

    @Override
    public void bridge$setOnFire(int tick, boolean callEvent) {
        setSecondsOnFire(tick, callEvent);
    }

    @ModifyArg(
            method = "move",
            index = 1,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/Block;stepOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V"))
    private BlockPos arclight$captureBlockWalk(BlockPos pos) {
        ArclightCaptures.captureDamageEventBlock(pos);
        return pos;
    }

    @Inject(
            method = "move",
            at =
                    @At(
                            value = "INVOKE",
                            shift = At.Shift.AFTER,
                            target =
                                    "Lnet/minecraft/world/level/block/Block;stepOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V"))
    private void arclight$resetBlockWalk(MoverType typeIn, Vec3 pos, CallbackInfo ci) {
        ArclightCaptures.captureDamageEventBlock(null);
    }

    @Inject(
            method = "move",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;onGround()Z"),
            slice =
                    @Slice(
                            from =
                                    @At(
                                            value = "INVOKE",
                                            target =
                                                    "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V")))
    private void arclight$move$blockCollide(MoverType typeIn, Vec3 pos, CallbackInfo ci) {
        if (horizontalCollision && this.bridge$getBukkitEntity() instanceof Vehicle vehicle) {
            org.bukkit.block.Block block =
                    ((WorldBridge) this.level())
                            .bridge$getWorld()
                            .getBlockAt(
                                    Mth.floor(this.getX()),
                                    Mth.floor(this.getY()),
                                    Mth.floor(this.getZ()));
            Vec3 vec3d = this.collide(pos);
            if (pos.x > vec3d.x) {
                block = block.getRelative(BlockFace.EAST);
            } else if (vec3d.x < vec3d.x) {
                block = block.getRelative(BlockFace.WEST);
            } else if (pos.z > vec3d.z) {
                block = block.getRelative(BlockFace.SOUTH);
            } else if (pos.z < vec3d.z) {
                block = block.getRelative(BlockFace.NORTH);
            }

            if (block.getType() != org.bukkit.Material.AIR) {
                VehicleBlockCollisionEvent event = new VehicleBlockCollisionEvent(vehicle, block);
                Bukkit.getPluginManager().callEvent(event);
            }
        }
    }

    @Inject(method = "absMoveTo(DDDFF)V", at = @At("RETURN"))
    private void arclight$loadChunk(
            double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
        if (this.valid)
            this.level()
                    .getChunk(
                            (int) Math.floor(this.getX()) >> 4, (int) Math.floor(this.getZ()) >> 4);
    }

    public boolean canCollideWith(Entity entity) {
        return this.isPushable();
    }

    @Override
    public boolean bridge$canCollideWith(Entity entity) {
        return canCollideWith(entity);
    }

    @Inject(
            method = "saveAsPassenger",
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE_ASSIGN",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;getEncodeId()Ljava/lang/String;"))
    public void arclight$writeUnlessRemoved$persistCheck(
            CompoundTag compound, CallbackInfoReturnable<Boolean> cir) {
        if (!this.persist) cir.setReturnValue(false);
    }

    @Inject(
            method = "saveWithoutId",
            at =
                    @At(
                            value = "INVOKE_ASSIGN",
                            ordinal = 1,
                            target =
                                    "Lnet/minecraft/nbt/CompoundTag;put(Ljava/lang/String;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;"))
    public void arclight$writeWithoutTypeId$InfiniteValueCheck(
            CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        if (Float.isNaN(this.getYRot())) {
            this.yRot = 0;
        }

        if (Float.isNaN(this.getXRot())) {
            this.xRot = 0;
        }
    }

    @Inject(
            method = "saveWithoutId",
            at =
                    @At(
                            value = "INVOKE",
                            shift = At.Shift.AFTER,
                            ordinal = 0,
                            target =
                                    "Lnet/minecraft/nbt/CompoundTag;putUUID(Ljava/lang/String;Ljava/util/UUID;)V"))
    public void arclight$writeWithoutTypeId$CraftBukkitNBT(
            CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        compound.putLong(
                "WorldUUIDLeast",
                ((WorldBridge) this.level()).bridge$getWorld().getUID().getLeastSignificantBits());
        compound.putLong(
                "WorldUUIDMost",
                ((WorldBridge) this.level()).bridge$getWorld().getUID().getMostSignificantBits());
        compound.putInt("Bukkit.updateLevel", CURRENT_LEVEL);
        compound.putInt("Spigot.ticksLived", this.tickCount);
        if (!this.persist) {
            compound.putBoolean("Bukkit.persist", this.persist);
        }
        if (!this.visibleByDefault) {
            compound.putBoolean("Bukkit.visibleByDefault", this.visibleByDefault);
        }
        if (this.persistentInvisibility) {
            compound.putBoolean("Bukkit.invisible", this.persistentInvisibility);
        }
        if (maxAirTicks != getDefaultMaxAirSupply()) {
            compound.putInt("Bukkit.MaxAirSupply", getMaxAirSupply());
        }
        this.luminara$savePaperEntityData(compound);
    }

    @Inject(method = "saveWithoutId", at = @At(value = "RETURN"))
    public void arclight$writeWithoutTypeId$StoreBukkitValues(
            CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.bukkitEntity != null) {
            this.bukkitEntity.storeBukkitValues(compound);
        }
    }

    @Inject(method = "load", at = @At(value = "RETURN"))
    public void arclight$read$ReadBukkitValues(CompoundTag compound, CallbackInfo ci) {
        // CraftBukkit start
        if ((Object) this instanceof LivingEntity entity) {
            this.tickCount = compound.getInt("Spigot.ticksLived");
        }
        this.persist =
                !compound.contains("Bukkit.persist") || compound.getBoolean("Bukkit.persist");
        this.visibleByDefault =
                !compound.contains("Bukkit.visibleByDefault")
                        || compound.getBoolean("Bukkit.visibleByDefault");
        // CraftBukkit end

        // CraftBukkit start - Reset world
        if ((Object) this instanceof ServerPlayer) {
            Server server = Bukkit.getServer();
            org.bukkit.World bworld = null;

            String worldName = compound.getString("world");

            if (compound.contains("WorldUUIDMost") && compound.contains("WorldUUIDLeast")) {
                UUID uid =
                        new UUID(
                                compound.getLong("WorldUUIDMost"),
                                compound.getLong("WorldUUIDLeast"));
                bworld = server.getWorld(uid);
            } else {
                bworld = server.getWorld(worldName);
            }

            if (bworld == null) {
                bworld =
                        ((WorldBridge) ((CraftServer) server).getServer().getLevel(Level.OVERWORLD))
                                .bridge$getWorld();
            }

            ((ServerPlayer) (Object) this)
                    .setServerLevel(bworld == null ? null : ((CraftWorld) bworld).getHandle());
        }
        this.getBukkitEntity().readBukkitValues(compound);
        if (compound.contains("Bukkit.invisible")) {
            boolean bukkitInvisible = compound.getBoolean("Bukkit.invisible");
            this.setInvisible(bukkitInvisible);
            this.persistentInvisibility = bukkitInvisible;
        }
        if (compound.contains("Bukkit.MaxAirSupply")) {
            maxAirTicks = compound.getInt("Bukkit.MaxAirSupply");
        }
        // CraftBukkit end
        this.luminara$loadPaperEntityData(compound);
    }

    @Inject(method = "setInvisible", cancellable = true, at = @At("HEAD"))
    private void arclight$preventVisible(boolean invisible, CallbackInfo ci) {
        if (this.persistentInvisibility) {
            ci.cancel();
        }
    }

    @Redirect(
            method =
                    "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            ordinal = 0,
                            target =
                                    "Lnet/minecraft/world/entity/Entity;captureDrops()Ljava/util/Collection;"))
    public Collection<ItemEntity> arclight$forceDrops(Entity entity) {
        Collection<ItemEntity> drops = entity.captureDrops();
        if (this instanceof LivingEntityBridge
                && ((LivingEntityBridge) this).bridge$isForceDrops()) {
            drops = null;
        }
        return drops;
    }

    @Inject(
            method =
                    "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILHARD,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    public void arclight$entityDropItem(
            ItemStack stack,
            float offsetY,
            CallbackInfoReturnable<ItemEntity> cir,
            ItemEntity itementity) {
        EntityDropItemEvent event =
                new EntityDropItemEvent(
                        this.getBukkitEntity(),
                        (org.bukkit.entity.Item)
                                ((EntityBridge) itementity).bridge$getBukkitEntity());
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            cir.setReturnValue(null);
        }
    }

    @Redirect(
            method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;addPassenger(Lnet/minecraft/world/entity/Entity;)V"))
    private void arclight$startRiding(Entity entity, Entity pPassenger) {
        if (!((EntityBridge) entity).bridge$addPassenger(pPassenger)) {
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

    @Override
    public List<Entity> bridge$getPassengers() {
        return passengers;
    }

    @Override
    public boolean bridge$addPassenger(Entity entity) {
        return addPassenger(entity);
    }

    public boolean addPassenger(Entity entity) {
        if (entity.getVehicle() != (Object) this) {
            throw new IllegalStateException("Use x.startRiding(y), not y.addPassenger(x)");
        } else {
            // CraftBukkit start
            com.google.common.base.Preconditions.checkState(
                    !((EntityBridge) entity).bridge$getPassengers().contains(this),
                    "Circular entity riding! %s %s",
                    this,
                    entity);

            CraftEntity craft =
                    (CraftEntity) ((EntityBridge) entity).bridge$getBukkitEntity().getVehicle();
            Entity orig = craft == null ? null : craft.getHandle();
            if (getBukkitEntity() instanceof Vehicle
                    && ((EntityBridge) entity).bridge$getBukkitEntity()
                            instanceof org.bukkit.entity.LivingEntity) {
                VehicleEnterEvent event =
                        new VehicleEnterEvent(
                                (Vehicle) getBukkitEntity(),
                                ((EntityBridge) entity).bridge$getBukkitEntity());
                // Suppress during worldgen
                if (this.valid) {
                    Bukkit.getPluginManager().callEvent(event);
                }
                CraftEntity craftn =
                        (CraftEntity) ((EntityBridge) entity).bridge$getBukkitEntity().getVehicle();
                Entity n = craftn == null ? null : craftn.getHandle();
                if (event.isCancelled() || n != orig) {
                    return false;
                }
            }
            // CraftBukkit end
            // Spigot start
            org.spigotmc.event.entity.EntityMountEvent event =
                    new org.spigotmc.event.entity.EntityMountEvent(
                            ((EntityBridge) entity).bridge$getBukkitEntity(),
                            this.getBukkitEntity());
            // Suppress during worldgen
            if (this.valid) {
                Bukkit.getPluginManager().callEvent(event);
            }
            if (event.isCancelled()) {
                return false;
            }
            // Spigot end
            if (this.passengers.isEmpty()) {
                this.passengers = ImmutableList.of(entity);
            } else {
                List<Entity> list = Lists.newArrayList(this.passengers);

                if (!this.level().isClientSide
                        && entity instanceof Player
                        && !(this.getFirstPassenger() instanceof Player)) {
                    list.add(0, entity);
                } else {
                    list.add(entity);
                }

                this.passengers = ImmutableList.copyOf(list);
            }

            this.gameEvent(GameEvent.ENTITY_MOUNT, entity);
        }
        return true; // CraftBukkit
    }

    @Override
    public boolean bridge$removePassenger(Entity entity) {
        return removePassenger(entity);
    }

    public boolean removePassenger(Entity entity) {
        // CraftBukkit
        if (entity.getVehicle() == (Object) this) {
            throw new IllegalStateException("Use x.stopRiding(y), not y.removePassenger(x)");
        } else {
            // CraftBukkit start
            CraftEntity craft =
                    (CraftEntity) ((EntityBridge) entity).bridge$getBukkitEntity().getVehicle();
            Entity orig = craft == null ? null : craft.getHandle();
            if (getBukkitEntity() instanceof Vehicle
                    && ((EntityBridge) entity).bridge$getBukkitEntity()
                            instanceof org.bukkit.entity.LivingEntity) {
                VehicleExitEvent event =
                        new VehicleExitEvent(
                                (Vehicle) getBukkitEntity(),
                                (org.bukkit.entity.LivingEntity)
                                        ((EntityBridge) entity).bridge$getBukkitEntity());
                // Suppress during worldgen
                if (this.valid) {
                    Bukkit.getPluginManager().callEvent(event);
                }
                CraftEntity craftn =
                        (CraftEntity) ((EntityBridge) entity).bridge$getBukkitEntity().getVehicle();
                Entity n = craftn == null ? null : craftn.getHandle();
                if (event.isCancelled() || n != orig) {
                    return false;
                }
            }
            // CraftBukkit end
            // Spigot start
            org.spigotmc.event.entity.EntityDismountEvent event =
                    new org.spigotmc.event.entity.EntityDismountEvent(
                            ((EntityBridge) entity).bridge$getBukkitEntity(),
                            this.getBukkitEntity());
            // Suppress during worldgen
            if (this.valid) {
                Bukkit.getPluginManager().callEvent(event);
            }
            if (event.isCancelled()) {
                return false;
            }
            // Spigot end
            if (this.passengers.size() == 1 && this.passengers.get(0) == entity) {
                this.passengers = ImmutableList.of();
            } else {
                this.passengers =
                        this.passengers.stream()
                                .filter(entity1 -> entity1 != entity)
                                .collect(ImmutableList.toImmutableList());
            }

            entity.boardingCooldown = 60;
            this.gameEvent(GameEvent.ENTITY_DISMOUNT, entity);
        }
        return true; // CraftBukkit
    }

    @Inject(
            method = "handleNetherPortal",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;"))
    public void arclight$changeDimension(CallbackInfo ci) {
        if (this instanceof ServerPlayerEntityBridge) {
            ((ServerPlayerEntityBridge) this)
                    .bridge$pushChangeDimensionCause(
                            PlayerTeleportEvent.TeleportCause.NETHER_PORTAL);
        }
    }

    @Inject(method = "setSwimming", cancellable = true, at = @At(value = "HEAD"))
    public void arclight$setSwimming$EntityToggleSwimEvent(boolean flag, CallbackInfo ci) {
        // CraftBukkit start
        if (this.isValid() && this.isSwimming() != flag && (Object) this instanceof LivingEntity) {
            if (CraftEventFactory.callToggleSwimEvent((LivingEntity) (Object) this, flag)
                    .isCancelled()) {
                ci.cancel();
            }
        }
        // CraftBukkit end
    }

    @Inject(method = "setAirSupply", cancellable = true, at = @At(value = "HEAD"))
    public void arclight$setAir$EntityAirChangeEvent(int air, CallbackInfo ci) {
        // CraftBukkit start
        EntityAirChangeEvent event = new EntityAirChangeEvent(this.getBukkitEntity(), air);
        // Suppress during worldgen
        if (this.valid) {
            event.getEntity().getServer().getPluginManager().callEvent(event);
        }
        if (event.isCancelled() && this.getAirSupply() != -1) {
            ci.cancel();
            ((SynchedEntityDataBridge) this.getEntityData()).bridge$markDirty(DATA_AIR_SUPPLY_ID);
            return;
        }
        this.entityData.set(DATA_AIR_SUPPLY_ID, event.getAmount());
        // CraftBukkit end
    }

    @Redirect(
            method = "thunderHit",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;setSecondsOnFire(I)V"))
    public void arclight$onStruckByLightning$EntityCombustByEntityEvent0(
            Entity entity, int seconds) {
        final org.bukkit.entity.Entity thisBukkitEntity = this.getBukkitEntity();
        final org.bukkit.entity.Entity stormBukkitEntity =
                ((EntityBridge) entity).bridge$getBukkitEntity();
        final PluginManager pluginManager = Bukkit.getPluginManager();
        // CraftBukkit start - Call a combust event when lightning strikes
        EntityCombustByEntityEvent entityCombustEvent =
                new EntityCombustByEntityEvent(stormBukkitEntity, thisBukkitEntity, 8);
        pluginManager.callEvent(entityCombustEvent);
        if (!entityCombustEvent.isCancelled()) {
            this.setSecondsOnFire(entityCombustEvent.getDuration());
        }
        // CraftBukkit end
    }

    @Redirect(
            method = "thunderHit",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    public boolean arclight$onStruckByLightning$EntityCombustByEntityEvent1(
            Entity entity, DamageSource source, float amount) {
        final org.bukkit.entity.Entity thisBukkitEntity = this.getBukkitEntity();
        final org.bukkit.entity.Entity stormBukkitEntity =
                ((EntityBridge) entity).bridge$getBukkitEntity();
        final PluginManager pluginManager = Bukkit.getPluginManager();
        if (thisBukkitEntity instanceof Hanging) {
            HangingBreakByEntityEvent hangingEvent =
                    new HangingBreakByEntityEvent((Hanging) thisBukkitEntity, stormBukkitEntity);
            pluginManager.callEvent(hangingEvent);

            if (hangingEvent.isCancelled()) {
                return false;
            }
        }

        if (this.fireImmune()) {
            return false;
        }
        CraftEventFactory.entityDamage = entity;
        if (!this.hurt(this.damageSources().lightningBolt(), amount)) {
            CraftEventFactory.entityDamage = null;
            return false;
        }
        return true;
    }

    @Override
    public void bridge$setRideCooldown(int rideCooldown) {
        this.boardingCooldown = rideCooldown;
    }

    @Override
    public int bridge$getRideCooldown() {
        return this.boardingCooldown;
    }

    public Entity teleportTo(ServerLevel world, PositionImpl blockPos) {
        arclight$tpPos = blockPos;
        return changeDimension(world);
    }

    public boolean teleportTo(
            ServerLevel worldserver,
            double d0,
            double d1,
            double d2,
            Set<RelativeMovement> set,
            float f,
            float f1,
            org.bukkit.event.player.PlayerTeleportEvent.TeleportCause cause) {
        return this.teleportTo(worldserver, d0, d1, d2, set, f, f1);
    }

    @Override
    public Entity bridge$teleportTo(ServerLevel world, PositionImpl blockPos) {
        return teleportTo(world, blockPos);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite(remap = false)
    @Nullable
    public Entity changeDimension(
            ServerLevel server, net.minecraftforge.common.util.ITeleporter teleporter) {
        if (!ForgeHooks.onTravelToDimension((Entity) (Object) this, server.dimension()))
            return null;
        if (this.level() instanceof ServerLevel && !this.isRemoved()) {
            this.level().getProfiler().push("changeDimension");
            if (server == null) {
                return null;
            }
            this.level().getProfiler().push("reposition");
            var bukkitPos = arclight$tpPos;
            arclight$tpPos = null;
            PortalInfo portalinfo =
                    bukkitPos == null
                            ? teleporter.getPortalInfo(
                                    (Entity) (Object) this, server, this::findDimensionEntryPoint)
                            : new PortalInfo(
                                    new Vec3(bukkitPos.x(), bukkitPos.y(), bukkitPos.z()),
                                    Vec3.ZERO,
                                    this.yRot,
                                    this.xRot);
            if (portalinfo == null) {
                return null;
            } else {
                ServerLevel world =
                        ((PortalInfoBridge) portalinfo).bridge$getWorld() == null
                                ? server
                                : ((PortalInfoBridge) portalinfo).bridge$getWorld();
                if (world == this.level()) {
                    this.moveTo(
                            portalinfo.pos.x,
                            portalinfo.pos.y,
                            portalinfo.pos.z,
                            portalinfo.yRot,
                            this.getXRot());
                    this.setDeltaMovement(portalinfo.speed);
                    return (Entity) (Object) this;
                }
                this.unRide();
                Entity transportedEntity =
                        teleporter.placeEntity(
                                (Entity) (Object) this,
                                (ServerLevel) this.level(),
                                world,
                                this.getYRot(),
                                spawnPortal -> {
                                    // Forge: Start vanilla logic
                                    this.level().getProfiler().popPush("reloading");
                                    Entity entity = this.getType().create(world);
                                    if (entity != null) {
                                        entity.restoreFrom((Entity) (Object) this);
                                        entity.moveTo(
                                                portalinfo.pos.x,
                                                portalinfo.pos.y,
                                                portalinfo.pos.z,
                                                portalinfo.yRot,
                                                entity.getXRot());
                                        entity.setDeltaMovement(portalinfo.speed);
                                        world.addDuringTeleport(entity);
                                        if (((WorldBridge) world).bridge$getTypeKey()
                                                        == LevelStem.END
                                                && Level.END != null /* fabric dimensions v1 */) {
                                            ArclightCaptures.captureEndPortalEntity(
                                                    (Entity) (Object) this, spawnPortal);
                                            ServerLevel.makeObsidianPlatform(world);
                                        }
                                    }
                                    return entity;
                                }); // Forge: End vanilla logic

                this.removeAfterChangingDimensions();
                this.level().getProfiler().pop();
                ((ServerLevel) this.level()).resetEmptyTime();
                world.resetEmptyTime();
                this.level().getProfiler().pop();
                return transportedEntity;
            }
        } else {
            return null;
        }
    }

    @Inject(method = "restoreFrom", at = @At("HEAD"))
    private void arclight$forwardHandle(Entity entityIn, CallbackInfo ci) {
        ((InternalEntityBridge) entityIn)
                .internal$getBukkitEntity()
                .setHandle((Entity) (Object) this);
        ((EntityBridge) this)
                .bridge$setBukkitEntity(
                        ((InternalEntityBridge) entityIn).internal$getBukkitEntity());
        if (entityIn instanceof Mob) {
            ((Mob) entityIn).dropLeash(true, false);
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Nullable
    @Overwrite
    protected PortalInfo findDimensionEntryPoint(ServerLevel world) {
        if (world == null) {
            return null;
        }
        boolean flag =
                ((WorldBridge) this.level()).bridge$getTypeKey() == LevelStem.END
                        && ((WorldBridge) world).bridge$getTypeKey() == LevelStem.OVERWORLD;
        boolean flag1 = ((WorldBridge) world).bridge$getTypeKey() == LevelStem.END;
        if (!flag && !flag1) {
            boolean flag2 = ((WorldBridge) world).bridge$getTypeKey() == LevelStem.NETHER;
            if (this.level().dimension() != Level.NETHER && !flag2) {
                return null;
            } else {
                WorldBorder worldborder = world.getWorldBorder();
                double d0 =
                        DimensionType.getTeleportationScale(
                                this.level().dimensionType(), world.dimensionType());
                BlockPos blockpos1 =
                        worldborder.clampToBounds(this.getX() * d0, this.getY(), this.getZ() * d0);

                CraftPortalEvent event =
                        this.callPortalEvent(
                                (Entity) (Object) this,
                                world,
                                new PositionImpl(
                                        blockpos1.getX(), blockpos1.getY(), blockpos1.getZ()),
                                PlayerTeleportEvent.TeleportCause.NETHER_PORTAL,
                                flag2 ? 16 : 128,
                                16);
                if (event == null) {
                    return null;
                }
                ServerLevel worldFinal =
                        (world = ((CraftWorld) event.getTo().getWorld()).getHandle());
                blockpos1 =
                        worldFinal
                                .getWorldBorder()
                                .clampToBounds(
                                        event.getTo().getX(),
                                        event.getTo().getY(),
                                        event.getTo().getZ());

                return this.getExitPortal(
                                world,
                                blockpos1,
                                flag2,
                                worldborder,
                                event.getSearchRadius(),
                                event.getCanCreatePortal(),
                                event.getCreationRadius())
                        .map(
                                result -> {
                                    BlockState blockstate =
                                            this.level().getBlockState(this.portalEntrancePos);
                                    Direction.Axis direction$axis;
                                    Vec3 vector3d;
                                    if (blockstate.hasProperty(
                                            BlockStateProperties.HORIZONTAL_AXIS)) {
                                        direction$axis =
                                                blockstate.getValue(
                                                        BlockStateProperties.HORIZONTAL_AXIS);
                                        BlockUtil.FoundRectangle teleportationrepositioner$result =
                                                BlockUtil.getLargestRectangleAround(
                                                        this.portalEntrancePos,
                                                        direction$axis,
                                                        21,
                                                        Direction.Axis.Y,
                                                        21,
                                                        pos -> {
                                                            return (this.level().getBlockState(pos)
                                                                    == blockstate);
                                                        });
                                        vector3d =
                                                this.getRelativePortalPosition(
                                                        direction$axis,
                                                        teleportationrepositioner$result);
                                    } else {
                                        direction$axis = Direction.Axis.X;
                                        vector3d = new Vec3(0.5D, 0.0D, 0.0D);
                                    }

                                    ArclightCaptures.captureCraftPortalEvent(event);
                                    return PortalShape.createPortalInfo(
                                            worldFinal,
                                            result,
                                            direction$axis,
                                            vector3d,
                                            (Entity) (Object) this,
                                            this.getDeltaMovement(),
                                            this.getYRot(),
                                            this.getXRot());
                                })
                        .orElse(null);
            }
        } else {
            BlockPos blockpos;
            if (flag1) {
                blockpos = ServerLevel.END_SPAWN_POINT;
            } else {
                blockpos =
                        world.getHeightmapPos(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                world.getSharedSpawnPos());
            }

            CraftPortalEvent event =
                    this.callPortalEvent(
                            (Entity) (Object) this,
                            world,
                            new PositionImpl(
                                    blockpos.getX() + 0.5D,
                                    blockpos.getY(),
                                    blockpos.getZ() + 0.5D),
                            PlayerTeleportEvent.TeleportCause.END_PORTAL,
                            0,
                            0);
            if (event == null) {
                return null;
            }

            PortalInfo portalInfo =
                    new PortalInfo(
                            new Vec3(
                                    event.getTo().getX(),
                                    event.getTo().getY(),
                                    event.getTo().getZ()),
                            this.getDeltaMovement(),
                            this.getYRot(),
                            this.getXRot());
            ((PortalInfoBridge) portalInfo)
                    .bridge$setWorld(((CraftWorld) event.getTo().getWorld()).getHandle());
            ((PortalInfoBridge) portalInfo).bridge$setPortalEventInfo(event);
            return portalInfo;
        }
    }

    protected CraftPortalEvent callPortalEvent(
            Entity entity,
            ServerLevel exitWorldServer,
            PositionImpl exitPosition,
            PlayerTeleportEvent.TeleportCause cause,
            int searchRadius,
            int creationRadius) {
        CraftEntity bukkitEntity = ((EntityBridge) entity).bridge$getBukkitEntity();
        Location enter = bukkitEntity.getLocation();
        Location exit =
                new Location(
                        ((WorldBridge) exitWorldServer).bridge$getWorld(),
                        exitPosition.x(),
                        exitPosition.y(),
                        exitPosition.z());
        EntityPortalEvent event = new EntityPortalEvent(bukkitEntity, enter, exit, searchRadius);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()
                || event.getTo() == null
                || event.getTo().getWorld() == null
                || !entity.isAlive()) {
            return null;
        }
        return new CraftPortalEvent(event);
    }

    protected Optional<BlockUtil.FoundRectangle> getExitPortal(
            ServerLevel serverWorld,
            BlockPos pos,
            boolean flag,
            WorldBorder worldborder,
            int searchRadius,
            boolean canCreatePortal,
            int createRadius) {
        return ((TeleporterBridge) serverWorld.getPortalForcer())
                .bridge$findPortal(pos, worldborder, searchRadius);
    }
}
