package org.craftamethyst.luminara.common.mixin.core.world.entity.player;

import com.mojang.datafixers.util.Either;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gameevent.GameEvent;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.entity.CraftPlayer;
import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerSpawnChangeEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.craftamethyst.luminara.common.adventure.PaperAdventure;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerDataBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerPaperStateBridge;
import org.craftamethyst.luminara.common.bridge.core.network.play.ServerPlayNetHandlerBridge;
import org.craftamethyst.luminara.common.bridge.core.util.FoodStatsBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Optional;
import java.util.Random;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityBridgeMixin_Fabric implements ServerPlayerEntityBridge {
    @Shadow @Final public MinecraftServer server;
    @Shadow public ServerGamePacketListenerImpl connection;
    @Shadow public int latency;

    @Shadow
    protected abstract int getCoprime(int value);

    @Shadow
    public abstract Either<Player.BedSleepingProblem, Unit> startSleepInBed(BlockPos position);

    @Unique private boolean luminara$joining = true;
    @Unique private boolean luminara$initialized;
    @Unique private boolean luminara$trackerDirty;
    @Unique private boolean luminara$forceDrops;
    @Unique private boolean luminara$canPickUpLoot = true;
    @Unique private int luminara$expToDrop;
    @Unique private PlayerTeleportEvent.TeleportCause luminara$teleportCause;
    @Unique private PlayerSpawnChangeEvent.Cause luminara$spawnChangeCause;
    @Unique private EntityExhaustionEvent.ExhaustionReason luminara$exhaustionReason;
    @Unique private EntityRegainHealthEvent.RegainReason luminara$regainReason;
    @Unique private EntityPotionEffectEvent.Action luminara$effectAction;
    @Unique private EntityPotionEffectEvent.Cause luminara$effectCause;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void luminara$initializePaperState(CallbackInfo ci) {
        ((ServerPlayerPaperStateBridge) this)
                .bridge$setMaxHealthCache(((ServerPlayer) (Object) this).getMaxHealth());
        luminara$initialized = true;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void luminara$finishJoining(CallbackInfo ci) {
        luminara$joining = false;
    }

    @Override
    public void bridge$unsetRemoved() {
        ((InternalEntityBridge) this).internal$unsetRemoved();
    }

    @Override
    public CraftPlayer bridge$getBukkitEntity() {
        return (CraftPlayer) ((InternalEntityBridge) this).internal$getBukkitEntity();
    }

    @Override
    public void bridge$pushChangeDimensionCause(PlayerTeleportEvent.TeleportCause cause) {
        luminara$teleportCause = cause;
    }

    @Override
    public Optional<PlayerTeleportEvent.TeleportCause> bridge$getTeleportCause() {
        try {
            return Optional.ofNullable(luminara$teleportCause);
        } finally {
            luminara$teleportCause = null;
        }
    }

    @Override
    public void bridge$pushChangeSpawnCause(PlayerSpawnChangeEvent.Cause cause) {
        luminara$spawnChangeCause = cause;
    }

    @Override
    public BlockPos bridge$getSpawnPoint(ServerLevel world) {
        BlockPos spawn = world.getSharedSpawnPos();
        if (!world.dimensionType().hasSkyLight()
                || world.serverLevelData.getGameType() == GameType.ADVENTURE) {
            return spawn;
        }
        int radius = Math.max(0, server.getSpawnRadius(world));
        int borderDistance =
                Mth.floor(world.getWorldBorder().getDistanceToBorder(spawn.getX(), spawn.getZ()));
        if (borderDistance < radius) radius = borderDistance;
        if (borderDistance <= 1) radius = 1;
        long candidateCount = (long) (radius * 2 + 1) * (radius * 2 + 1);
        int count = candidateCount > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) candidateCount;
        int step = getCoprime(count);
        int start = new Random().nextInt(count);
        for (int index = 0; index < count; index++) {
            int candidate = (start + step * index) % count;
            int xOffset = candidate % (radius * 2 + 1);
            int zOffset = candidate / (radius * 2 + 1);
            BlockPos safe =
                    PlayerRespawnLogic.getOverworldRespawnPos(
                            world,
                            spawn.getX() + xOffset - radius,
                            spawn.getZ() + zOffset - radius);
            if (safe != null) return safe;
        }
        return spawn;
    }

    @Override
    public Entity bridge$changeDimension(
            ServerLevel world, PlayerTeleportEvent.TeleportCause cause) {
        bridge$pushChangeDimensionCause(cause);
        return ((ServerPlayer) (Object) this).changeDimension(world);
    }

    @Override
    public boolean bridge$isMovementBlocked() {
        ServerPlayer player = (ServerPlayer) (Object) this;
        return player.isImmobile() || !bridge$getBukkitEntity().isOnline();
    }

    @Override
    public boolean bridge$isJoining() {
        return luminara$joining;
    }

    @Override
    public void bridge$reset() {
        ServerPlayer player = (ServerPlayer) (Object) this;
        ServerPlayerPaperStateBridge paperState = (ServerPlayerPaperStateBridge) this;
        float experienceProgressBeforeReset = 0.0F;
        if (paperState.bridge$getKeepLevel()) {
            experienceProgressBeforeReset = player.experienceProgress;
            paperState.bridge$setNewTotalExp(player.totalExperience);
            paperState.bridge$setNewLevel(player.experienceLevel);
        }
        player.setHealth(player.getMaxHealth());
        player.stopUsingItem();
        player.setRemainingFireTicks(0);
        player.resetFallDistance();
        FoodData foodData = new FoodData();
        ((FoodStatsBridge) foodData).bridge$setEntityHuman(player);
        ((PlayerDataBridge) player).bridge$setFoodData(foodData);
        player.experienceLevel = paperState.bridge$getNewLevel();
        player.totalExperience = paperState.bridge$getNewTotalExp();
        player.experienceProgress = 0.0F;
        player.deathTime = 0;
        player.setArrowCount(0);
        bridge$removeAllEffects(EntityPotionEffectEvent.Cause.DEATH);
        player.effectsDirty = true;
        player.containerMenu = player.inventoryMenu;
        player.lastHurtByPlayer = null;
        player.lastHurtByMob = null;
        player.combatTracker = new CombatTracker(player);
        player.lastSentExp = -1;
        if (paperState.bridge$getKeepLevel()) {
            player.experienceProgress = experienceProgressBeforeReset;
        } else {
            player.giveExperiencePoints(paperState.bridge$getNewExp());
        }
        paperState.bridge$setKeepLevel(false);
        player.setDeltaMovement(0.0, 0.0, 0.0);
    }

    @Override
    public boolean bridge$initialized() {
        return luminara$initialized;
    }

    @Override
    public boolean bridge$isTrackerDirty() {
        return luminara$trackerDirty;
    }

    @Override
    public void bridge$setTrackerDirty(boolean dirty) {
        luminara$trackerDirty = dirty;
    }

    @Override
    public void bridge$sendActionBar(Component message) {
        connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                        PaperAdventure.asVanilla(message)));
    }

    @Override
    public void bridge$sendTitle(Title title) {
        Title.Times times = title.times();
        if (times != null) {
            connection.send(
                    new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(
                            (int) times.fadeIn().toMillis() / 50,
                            (int) times.stay().toMillis() / 50,
                            (int) times.fadeOut().toMillis() / 50));
        }
        connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                        PaperAdventure.asVanilla(title.title())));
        connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                        PaperAdventure.asVanilla(title.subtitle())));
    }

    @Override
    public int bridge$getPing() {
        return ((ServerPlayNetHandlerBridge) connection).bridge$getLatency();
    }

    @Override
    public void bridge$updateCommands() {
        server.getCommands().sendCommands((ServerPlayer) (Object) this);
    }

    @Override
    public Either<Player.BedSleepingProblem, Unit> bridge$trySleep(
            BlockPos position, boolean force) {
        return startSleepInBed(position);
    }

    @Override
    public void bridge$pushExhaustReason(EntityExhaustionEvent.ExhaustionReason reason) {
        luminara$exhaustionReason = reason;
    }

    @Override
    public float bridge$getAttackCooldown() {
        return ((ServerPlayer) (Object) this).getAttackStrengthScale(0.5F);
    }

    @Override
    public void bridge$resetAttackCooldown() {
        ((ServerPlayer) (Object) this).resetAttackStrengthTicker();
    }

    @Override
    public void bridge$setSlot(EquipmentSlot slot, ItemStack stack, boolean silent) {
        ((ServerPlayer) (Object) this).setItemSlot(slot, stack);
    }

    @Override
    public void bridge$playEquipSound(
            EquipmentSlot slot, ItemStack oldItem, ItemStack newItem, boolean silent) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (oldItem.isEmpty() && newItem.isEmpty()) return;
        if (ItemStack.isSameItemSameTags(oldItem, newItem) || player.tickCount == 0) return;
        Equipable equipable = Equipable.get(newItem);
        if (equipable == null || player.isSpectator() || equipable.getEquipmentSlot() != slot)
            return;
        if (!player.level().isClientSide && !player.isSilent() && !silent) {
            player.level()
                    .playSound(
                            null,
                            player.getX(),
                            player.getY(),
                            player.getZ(),
                            equipable.getEquipSound(),
                            player.getSoundSource(),
                            1.0F,
                            1.0F);
        }
        if (((PlayerDataBridge) player).bridge$doesEmitEquipEvent(slot)) {
            player.gameEvent(GameEvent.EQUIP);
        }
    }

    @Override
    public boolean bridge$canPickUpLoot() {
        return luminara$canPickUpLoot;
    }

    @Override
    public boolean bridge$isForceDrops() {
        return luminara$forceDrops;
    }

    @Override
    public int bridge$getExpReward() {
        return ((ServerPlayer) (Object) this).getExperienceReward();
    }

    @Override
    public void bridge$setExpToDrop(int amount) {
        luminara$expToDrop = amount;
    }

    @Override
    public int bridge$getExpToDrop() {
        return luminara$expToDrop;
    }

    @Override
    public void bridge$pushHealReason(EntityRegainHealthEvent.RegainReason reason) {
        luminara$regainReason = reason;
    }

    @Override
    public void bridge$heal(float amount, EntityRegainHealthEvent.RegainReason reason) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        bridge$pushHealReason(reason);
        EntityRegainHealthEvent.RegainReason eventReason =
                luminara$regainReason == null
                        ? EntityRegainHealthEvent.RegainReason.CUSTOM
                        : luminara$regainReason;
        luminara$regainReason = null;
        EntityRegainHealthEvent event =
                new EntityRegainHealthEvent(bridge$getBukkitEntity(), amount, eventReason);
        if (((EntityBridge) this).bridge$isValid()) Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled()) player.setHealth(player.getHealth() + (float) event.getAmount());
    }

    @Override
    public void bridge$pushEffectCause(EntityPotionEffectEvent.Cause cause) {
        luminara$effectCause = cause;
    }

    @Override
    public boolean bridge$addEffect(MobEffectInstance effect, EntityPotionEffectEvent.Cause cause) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        MobEffectInstance previous = player.getEffect(effect.getEffect());
        boolean override = previous != null && new MobEffectInstance(previous).update(effect);
        bridge$pushEffectCause(cause);
        EntityPotionEffectEvent.Cause eventCause =
                bridge$getEffectCause().orElse(EntityPotionEffectEvent.Cause.UNKNOWN);
        EntityPotionEffectEvent event =
                CraftEventFactory.callEntityPotionEffectChangeEvent(
                        player, previous, effect, eventCause, override);
        if (event.isCancelled()) return false;
        boolean changed = player.addEffect(effect);
        if (changed)
            luminara$effectAction =
                    previous == null
                            ? EntityPotionEffectEvent.Action.ADDED
                            : EntityPotionEffectEvent.Action.CHANGED;
        return changed;
    }

    @Override
    public boolean bridge$removeEffect(MobEffect effect, EntityPotionEffectEvent.Cause cause) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        MobEffectInstance previous = player.getEffect(effect);
        if (previous == null) return false;
        bridge$pushEffectCause(cause);
        EntityPotionEffectEvent.Cause eventCause =
                bridge$getEffectCause().orElse(EntityPotionEffectEvent.Cause.UNKNOWN);
        EntityPotionEffectEvent event =
                CraftEventFactory.callEntityPotionEffectChangeEvent(
                        player, previous, null, eventCause);
        if (event.isCancelled()) return false;
        boolean removed = player.removeEffect(effect);
        if (removed) luminara$effectAction = EntityPotionEffectEvent.Action.REMOVED;
        return removed;
    }

    @Override
    public boolean bridge$removeAllEffects(EntityPotionEffectEvent.Cause cause) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        boolean removed = false;
        for (MobEffectInstance effect : new ArrayList<>(player.getActiveEffects())) {
            removed |= bridge$removeEffect(effect.getEffect(), cause);
        }
        if (removed) luminara$effectAction = EntityPotionEffectEvent.Action.CLEARED;
        return removed;
    }

    @Override
    public Optional<EntityPotionEffectEvent.Cause> bridge$getEffectCause() {
        try {
            return Optional.ofNullable(luminara$effectCause);
        } finally {
            luminara$effectCause = null;
        }
    }

    @Override
    public EntityPotionEffectEvent.Action bridge$getAndResetAction() {
        EntityPotionEffectEvent.Action action = luminara$effectAction;
        luminara$effectAction = null;
        return action;
    }
}
