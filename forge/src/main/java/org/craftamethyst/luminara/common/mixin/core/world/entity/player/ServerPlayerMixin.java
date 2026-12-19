package org.craftamethyst.luminara.common.mixin.core.world.entity.player;

import com.mojang.datafixers.util.Either;

import net.minecraft.BlockUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.PositionImpl;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.server.ServerLifecycleHooks;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.WeatherType;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.CraftWorldBorder;
import org.bukkit.craftbukkit.v.block.CraftBlock;
import org.bukkit.craftbukkit.v.entity.CraftPlayer;
import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.craftbukkit.v.event.CraftPortalEvent;
import org.bukkit.craftbukkit.v.inventory.CraftItemStack;
import org.bukkit.craftbukkit.v.scoreboard.CraftScoreboardManager;
import org.bukkit.craftbukkit.v.util.BlockStateListPopulator;
import org.bukkit.craftbukkit.v.util.CraftChatMessage;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.MainHand;
import org.craftamethyst.luminara.common.bridge.core.block.PortalInfoBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.inventory.container.ContainerBridge;
import org.craftamethyst.luminara.common.bridge.core.network.play.ServerPlayNetHandlerBridge;
import org.craftamethyst.luminara.common.bridge.core.util.FoodStatsBridge;
import org.craftamethyst.luminara.common.bridge.core.world.TeleporterBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerWorldBridge;
import org.craftamethyst.luminara.common.mod.server.block.ChestBlockDoubleInventoryHacks;
import org.craftamethyst.luminara.common.mod.util.ArclightCaptures;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.*;
import java.util.function.Consumer;

import javax.annotation.Nullable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin extends PlayerMixin implements ServerPlayerEntityBridge {

    // @formatter:off
    @Shadow @Final public MinecraftServer server;

    @Shadow @Final public ServerPlayerGameMode gameMode;

    @Shadow public ServerGamePacketListenerImpl connection;

    @Shadow public boolean isChangingDimension;

    @Shadow public boolean wonGame;

    @Shadow public int lastSentExp;

    @Shadow public int containerCounter;

    @Shadow public int latency;

    public String displayName;
    public Component listName;
    public org.bukkit.Location compassTarget;
    public double maxHealthCache;
    public boolean joining = true;
    public boolean sentListPacket = false;
    public Integer clientViewDistance;
    public long timeOffset = 0;
    public boolean relativeTime = true;
    public WeatherType weather = null;
    public WeatherType oldWeather = null;
    public String locale = "en_us";
    private final SectionPos empty = SectionPos.of(0, 0, 0);

    @Shadow private boolean seenCredits;

    @Shadow @Nullable private Vec3 enteredNetherPosition;

    @Shadow private float lastSentHealth;

    @Shadow private int lastSentFood;

    @Shadow(remap = false)
    private String language;

    @Shadow private ResourceKey<Level> respawnDimension;

    @Shadow(remap = false)
    private boolean hasTabListName;

    @Shadow(remap = false)
    private Component tabListDisplayName;

    @Shadow @Nullable private BlockPos respawnPosition;

    @Shadow private float respawnAngle;

    @Shadow private boolean respawnForced;

    private float pluginRainPosition;
    private float pluginRainPositionPrevious;
    private boolean arclight$initialized = false;
    private transient PlayerTeleportEvent.TeleportCause arclight$cause;
    @org.spongepowered.asm.mixin.Unique private org.bukkit.Location luminara$teleportDestination;

    @org.spongepowered.asm.mixin.Unique
    private Set<RelativeMovement> luminara$teleportRelativeArguments;

    private transient BlockStateListPopulator arclight$populator;
    private transient PlayerSpawnChangeEvent.Cause arclight$spawnChangeCause;

    @Shadow
    protected abstract int getCoprime(int p_205735_1_);

    // @formatter:on

    @Shadow
    public abstract boolean isSpectator();

    @Shadow
    public abstract void resetStat(Stat<?> stat);

    @Shadow
    public abstract void closeContainer();

    @Shadow
    public abstract void setCamera(Entity entityToSpectate);

    @Shadow
    public abstract ServerLevel serverLevel();

    @Shadow
    public abstract void triggerDimensionChangeTriggers(ServerLevel p_213846_1_);

    @Shadow
    public abstract void teleportTo(
            ServerLevel newWorld, double x, double y, double z, float yaw, float pitch);

    @Shadow
    public abstract void giveExperiencePoints(int p_195068_1_);

    @Shadow
    @Nullable
    public abstract BlockPos getRespawnPosition();

    @Shadow
    public abstract float getRespawnAngle();

    @Shadow
    protected abstract void tellNeutralMobsThatIDied();

    @Shadow
    protected abstract void createEndPlatform(ServerLevel p_242110_1_, BlockPos p_242110_2_);

    @Shadow
    public abstract boolean isCreative();

    @Shadow
    protected abstract boolean bedBlocked(BlockPos p_241156_1_, Direction p_241156_2_);

    @Shadow
    protected abstract boolean bedInRange(BlockPos p_241147_1_, Direction p_241147_2_);

    @Shadow
    public abstract void resetFallDistance();

    @Shadow
    public abstract void shadow$nextContainerCounter();

    @Shadow
    public abstract void initMenu(AbstractContainerMenu p_143400_);

    @Shadow
    public abstract boolean teleportTo(
            ServerLevel p_265564_,
            double p_265424_,
            double p_265680_,
            double p_265312_,
            Set<RelativeMovement> p_265192_,
            float p_265059_,
            float p_265266_);

    @Shadow
    public abstract void sendSystemMessage(Component p_215097_);

    @Shadow
    public abstract void setServerLevel(ServerLevel p_284971_);

    @Inject(method = "<init>", at = @At("RETURN"))
    public void arclight$init(CallbackInfo ci) {
        this.displayName = this.getGameProfile() != null ? getScoreboardName() : "~FakePlayer~";
        this.bukkitPickUpLoot = true;
        ((org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerPaperStateBridge)
                        this)
                .bridge$setMaxHealthCache(this.getMaxHealth());
        this.arclight$initialized = true;
    }

    @Override
    public boolean bridge$initialized() {
        return this.arclight$initialized;
    }

    public final BlockPos getSpawnPoint(ServerLevel worldserver) {
        BlockPos blockposition = worldserver.getSharedSpawnPos();
        if (worldserver.dimensionType().hasSkyLight()
                && worldserver.serverLevelData.getGameType() != GameType.ADVENTURE) {
            long k;
            long l;
            int i = Math.max(0, this.server.getSpawnRadius(worldserver));
            int j =
                    Mth.floor(
                            worldserver
                                    .getWorldBorder()
                                    .getDistanceToBorder(
                                            blockposition.getX(), blockposition.getZ()));
            if (j < i) {
                i = j;
            }
            if (j <= 1) {
                i = 1;
            }
            int i1 =
                    (l = (k = (long) (i * 2 + 1)) * k) > Integer.MAX_VALUE
                            ? Integer.MAX_VALUE
                            : (int) l;
            int j1 = this.getCoprime(i1);
            int k1 = new Random().nextInt(i1);
            for (int l1 = 0; l1 < i1; ++l1) {
                int i2 = (k1 + j1 * l1) % i1;
                int j2 = i2 % (i * 2 + 1);
                int k2 = i2 / (i * 2 + 1);
                BlockPos blockposition1 =
                        PlayerRespawnLogic.getOverworldRespawnPos(
                                worldserver,
                                blockposition.getX() + j2 - i,
                                blockposition.getZ() + k2 - i);
                if (blockposition1 == null) continue;
                return blockposition1;
            }
        }
        return blockposition;
    }

    @Override
    public BlockPos bridge$getSpawnPoint(ServerLevel world) {
        return getSpawnPoint(world);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void arclight$readExtra(CompoundTag compound, CallbackInfo ci) {
        this.getBukkitEntity().readExtraData(compound);
        String spawnWorld = compound.getString("SpawnWorld");
        CraftWorld oldWorld = (CraftWorld) Bukkit.getWorld(spawnWorld);
        if (oldWorld != null) {
            this.respawnDimension = oldWorld.getHandle().dimension();
        }
    }

    @Redirect(
            method = "addAdditionalSaveData",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;hasExactlyOnePlayerPassenger()Z"))
    private boolean arclight$nonPersistVehicle(Entity entity) {
        Entity entity1 = this.getVehicle();
        boolean persistVehicle = true;
        if (entity1 != null) {
            Entity vehicle;
            for (vehicle = entity1; vehicle != null; vehicle = vehicle.getVehicle()) {
                if (!((EntityBridge) vehicle).bridge$isPersist()) {
                    persistVehicle = false;
                    break;
                }
            }
        }
        return persistVehicle && entity.hasExactlyOnePlayerPassenger();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void arclight$writeExtra(CompoundTag compound, CallbackInfo ci) {
        this.getBukkitEntity().setExtraData(compound);
    }

    public void spawnIn(Level world) {
        this.setLevel(world);
        if (world == null) {
            this.revive();
            Vec3 position = null;
            if (this.respawnDimension != null
                    && (world =
                                    ServerLifecycleHooks.getCurrentServer()
                                            .getLevel(this.respawnDimension))
                            != null
                    && this.getRespawnPosition() != null) {
                position =
                        Player.findRespawnPositionAndUseSpawnBlock(
                                        (ServerLevel) world,
                                        this.getRespawnPosition(),
                                        this.getRespawnAngle(),
                                        false,
                                        false)
                                .orElse(null);
            }
            if (world == null || position == null) {
                world = ((CraftWorld) Bukkit.getServer().getWorlds().get(0)).getHandle();
                position = Vec3.atCenterOf(((ServerLevel) world).getSharedSpawnPos());
            }
            this.setLevel(world);
            this.setPos(position.x(), position.y(), position.z());
        }
        this.gameMode.setLevel((ServerLevel) world);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void arclight$joining(CallbackInfo ci) {
        if (this.joining) {
            this.joining = false;
        }
    }

    @Redirect(
            method = "doTick",
            at =
                    @At(
                            value = "NEW",
                            target =
                                    "net/minecraft/network/protocol/game/ClientboundSetHealthPacket"))
    private ClientboundSetHealthPacket arclight$useScaledHealth(
            float healthIn, int foodLevelIn, float saturationLevelIn) {
        return new ClientboundSetHealthPacket(
                this.getBukkitEntity().getScaledHealth(), foodLevelIn, saturationLevelIn);
    }

    @Inject(
            method = "doTick",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/server/level/ServerPlayer;tickCount:I"))
    private void arclight$updateHealthAndExp(CallbackInfo ci) {
        if (((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                this)
                        .bridge$getMaxHealthCache()
                != this.getMaxHealth()) {
            this.getBukkitEntity().updateScaledHealth();
        }
        if (this.oldLevel == -1) {
            this.oldLevel = this.experienceLevel;
        }
        if (this.oldLevel != this.experienceLevel) {
            CraftEventFactory.callPlayerLevelChangeEvent(
                    this.getBukkitEntity(), this.oldLevel, this.experienceLevel);
            this.oldLevel = this.experienceLevel;
        }
        if (this.getBukkitEntity().hasClientWorldBorder()) {
            ((CraftWorldBorder) this.getBukkitEntity().getWorldBorder()).getHandle().tick();
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void die(DamageSource damagesource) {
        this.gameEvent(GameEvent.ENTITY_DIE);
        if (net.minecraftforge.common.ForgeHooks.onLivingDeath(
                (ServerPlayer) (Object) this, damagesource)) return;
        boolean flag = this.level().getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES);
        boolean keepInventory =
                this.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)
                        || this.isSpectator();
        Inventory copyInv;
        if (keepInventory) {
            copyInv = this.getInventory();
        } else {
            copyInv = new Inventory((ServerPlayer) (Object) this);
            copyInv.replaceWith(this.getInventory());
        }
        this.dropAllDeathLoot(damagesource);

        Component defaultMessage = this.getCombatTracker().getDeathMessage();
        String deathmessage = defaultMessage.getString();
        List<org.bukkit.inventory.ItemStack> loot = new ArrayList<>();
        Collection<ItemEntity> drops = this.captureDrops(null);
        if (drops != null) {
            for (ItemEntity entity : drops) {
                CraftItemStack craftItemStack = CraftItemStack.asCraftMirror(entity.getItem());
                loot.add(craftItemStack);
            }
        }
        ((org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerPaperStateBridge)
                        this)
                .bridge$setKeepLevel(keepInventory);
        if (!keepInventory) {
            this.getInventory().replaceWith(copyInv);
        }
        PlayerDeathEvent event =
                CraftEventFactory.callPlayerDeathEvent(
                        (ServerPlayer) (Object) this,
                        loot,
                        org.craftamethyst.luminara.common.adventure.PaperAdventure.asAdventure(
                                defaultMessage),
                        deathmessage,
                        keepInventory,
                        damagesource);
        if (event.isCancelled()) {
            if (!keepInventory) this.getInventory().replaceWith(copyInv);
            return;
        }
        if (this.containerMenu != this.inventoryMenu) {
            this.closeContainer();
        }
        String deathMessage = event.getDeathMessage();
        final Component itextcomponent;
        if (deathMessage == null) {
            // fallback to vanilla message when plugins do not explicitly provide one
            itextcomponent = this.getCombatTracker().getDeathMessage();
        } else if (!deathMessage.isEmpty()) {
            if (deathMessage.equals(deathmessage)) {
                itextcomponent = this.getCombatTracker().getDeathMessage();
            } else {
                itextcomponent = CraftChatMessage.fromStringOrNull(deathMessage);
            }
        } else {
            itextcomponent = null;
        }

        if (flag && itextcomponent != null) {
            this.connection.send(
                    new ClientboundPlayerCombatKillPacket(this.getId(), itextcomponent),
                    PacketSendListener.exceptionallySend(
                            () -> {
                                String s = itextcomponent.getString(256);
                                Component component1 =
                                        Component.translatable(
                                                "death.attack.message_too_long",
                                                Component.literal(s)
                                                        .withStyle(ChatFormatting.YELLOW));
                                Component component2 =
                                        Component.translatable(
                                                        "death.attack.even_more_magic",
                                                        this.getDisplayName())
                                                .withStyle(
                                                        p_143420_ -> {
                                                            return p_143420_.withHoverEvent(
                                                                    new HoverEvent(
                                                                            HoverEvent.Action
                                                                                    .SHOW_TEXT,
                                                                            component1));
                                                        });
                                return new ClientboundPlayerCombatKillPacket(
                                        this.getId(), component2);
                            }));
            Team scoreboardteambase = this.getTeam();
            if (scoreboardteambase != null
                    && scoreboardteambase.getDeathMessageVisibility() != Team.Visibility.ALWAYS) {
                if (scoreboardteambase.getDeathMessageVisibility()
                        == Team.Visibility.HIDE_FOR_OTHER_TEAMS) {
                    this.server
                            .getPlayerList()
                            .broadcastSystemToTeam((ServerPlayer) (Object) this, itextcomponent);
                } else if (scoreboardteambase.getDeathMessageVisibility()
                        == Team.Visibility.HIDE_FOR_OWN_TEAM) {
                    this.server
                            .getPlayerList()
                            .broadcastSystemToAllExceptTeam(
                                    (ServerPlayer) (Object) this, itextcomponent);
                }
            } else {
                this.server.getPlayerList().broadcastSystemMessage(itextcomponent, false);
            }
        } else {
            // Either showDeathMessages gamerule is false, or a plugin intentionally
            // cleared the death message (empty string). Only send an empty combat
            // packet so the client still gets the death screen but no chat message.
            this.connection.send(
                    new ClientboundPlayerCombatKillPacket(this.getId(), CommonComponents.EMPTY));
        }
        this.removeEntitiesOnShoulder();

        if (this.level().getGameRules().getBoolean(GameRules.RULE_FORGIVE_DEAD_PLAYERS)) {
            this.tellNeutralMobsThatIDied();
        }

        this.dropExperience();

        if (!event.getKeepInventory()) {
            this.getInventory().clearContent();
        }
        this.setCamera((ServerPlayer) (Object) this);
        ((CraftScoreboardManager) Bukkit.getScoreboardManager())
                .getScoreboardScores(
                        ObjectiveCriteria.DEATH_COUNT, this.getScoreboardName(), Score::increment);

        LivingEntity entityliving = this.getKillCredit();
        if (entityliving != null) {
            this.awardStat(Stats.ENTITY_KILLED_BY.get(entityliving.getType()));
            entityliving.awardKillScore(
                    (ServerPlayer) (Object) this, this.deathScore, damagesource);
            this.createWitherRose(entityliving);
        }

        this.level().broadcastEntityEvent((ServerPlayer) (Object) this, (byte) 3);
        this.awardStat(Stats.DEATHS);
        this.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH));
        this.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        this.clearFire();
        this.setTicksFrozen(0);
        this.setSharedFlagOnFire(false);
        this.getCombatTracker().recheckStatus();
        this.setLastDeathLocation(
                Optional.of(GlobalPos.of(this.level().dimension(), this.blockPosition())));
    }

    @Redirect(
            method = "awardKillScore",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/scores/Scoreboard;forAllObjectives(Lnet/minecraft/world/scores/criteria/ObjectiveCriteria;Ljava/lang/String;Ljava/util/function/Consumer;)V"))
    private void arclight$useCustomScoreboard(
            Scoreboard scoreboard,
            ObjectiveCriteria p_197893_1_,
            String p_197893_2_,
            Consumer<Score> p_197893_3_) {
        ((CraftServer) Bukkit.getServer())
                .getScoreboardManager()
                .getScoreboardScores(p_197893_1_, p_197893_2_, p_197893_3_);
    }

    @Redirect(
            method = "handleTeamKill",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/scores/Scoreboard;forAllObjectives(Lnet/minecraft/world/scores/criteria/ObjectiveCriteria;Ljava/lang/String;Ljava/util/function/Consumer;)V"))
    private void arclight$teamKill(
            Scoreboard scoreboard,
            ObjectiveCriteria p_197893_1_,
            String p_197893_2_,
            Consumer<Score> p_197893_3_) {
        ((CraftServer) Bukkit.getServer())
                .getScoreboardManager()
                .getScoreboardScores(p_197893_1_, p_197893_2_, p_197893_3_);
    }

    @Inject(method = "isPvpAllowed", cancellable = true, at = @At("HEAD"))
    private void arclight$pvpMode(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(((WorldBridge) this.level()).bridge$isPvpMode());
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Nullable
    @Overwrite
    protected PortalInfo findDimensionEntryPoint(ServerLevel level) {
        PortalInfo portalinfo = super.findDimensionEntryPoint(level);
        level =
                portalinfo == null || ((PortalInfoBridge) portalinfo).bridge$getWorld() == null
                        ? level
                        : ((PortalInfoBridge) portalinfo).bridge$getWorld();
        if (portalinfo != null
                && ((WorldBridge) this.level()).bridge$getTypeKey() == LevelStem.OVERWORLD
                && ((WorldBridge) level).bridge$getTypeKey() == LevelStem.END) {
            Vec3 vector3d = portalinfo.pos.add(0.0D, -1.0D, 0.0D);
            PortalInfo newInfo = new PortalInfo(vector3d, Vec3.ZERO, 90.0F, 0.0F);
            ((PortalInfoBridge) newInfo).bridge$setWorld(level);
            ((PortalInfoBridge) newInfo)
                    .bridge$setPortalEventInfo(
                            ((PortalInfoBridge) portalinfo).bridge$getPortalEventInfo());
            return newInfo;
        } else {
            return portalinfo;
        }
    }

    @Override
    public Entity bridge$changeDimension(
            ServerLevel world, PlayerTeleportEvent.TeleportCause cause) {
        this.arclight$cause = cause;
        return changeDimension(world);
    }

    @Override
    public boolean bridge$teleportAfterEvent(
            ServerLevel world,
            org.bukkit.Location destination,
            Set<RelativeMovement> relativeArguments,
            PlayerTeleportEvent.TeleportCause cause) {
        this.arclight$cause = cause;
        this.luminara$teleportDestination = destination.clone();
        this.luminara$teleportRelativeArguments = relativeArguments;
        try {
            return changeDimension(world, new ITeleporter() {}) != null;
        } finally {
            this.luminara$teleportDestination = null;
            this.luminara$teleportRelativeArguments = null;
            this.arclight$cause = null;
        }
    }

    public boolean teleportTo(
            ServerLevel worldserver,
            double d0,
            double d1,
            double d2,
            Set<RelativeMovement> set,
            float f,
            float f1,
            PlayerTeleportEvent.TeleportCause cause) {
        this.arclight$cause = cause;
        return this.teleportTo(worldserver, d0, d1, d2, set, f, f1);
    }

    @Inject(
            method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;teleport(DDDFFLjava/util/Set;)V"))
    private void arclight$forwardReason(
            ServerLevel p_265564_,
            double p_265424_,
            double p_265680_,
            double p_265312_,
            Set<RelativeMovement> p_265192_,
            float p_265059_,
            float p_265266_,
            CallbackInfoReturnable<Boolean> cir) {
        var teleportCause = arclight$cause;
        arclight$cause = null;
        ((ServerPlayNetHandlerBridge) this.connection).bridge$pushTeleportCause(teleportCause);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite(remap = false)
    @Nullable
    public Entity changeDimension(ServerLevel server, ITeleporter teleporter) {
        if (this.isSleeping()) {
            return (ServerPlayer) (Object) this;
        }
        if (!ForgeHooks.onTravelToDimension((ServerPlayer) (Object) this, server.dimension()))
            return null;

        PlayerTeleportEvent.TeleportCause cause =
                arclight$cause == null ? PlayerTeleportEvent.TeleportCause.UNKNOWN : arclight$cause;
        arclight$cause = null;

        // this.invulnerableDimensionChange = true;
        ServerLevel serverworld = this.serverLevel();
        ResourceKey<LevelStem> registrykey = ((WorldBridge) serverworld).bridge$getTypeKey();
        if (registrykey == LevelStem.END
                && ((WorldBridge) server).bridge$getTypeKey() == LevelStem.OVERWORLD
                && teleporter.isVanilla()) {
            // Forge: Fix non-vanilla teleporters triggering end credits
            this.isChangingDimension = true;
            this.unRide();
            this.serverLevel()
                    .removePlayerImmediately(
                            (ServerPlayer) (Object) this, Entity.RemovalReason.CHANGED_DIMENSION);
            if (!this.wonGame) {
                this.wonGame = true;
                this.connection.send(
                        new ClientboundGameEventPacket(
                                ClientboundGameEventPacket.WIN_GAME,
                                this.seenCredits ? 0.0F : 1.0F));
                this.seenCredits = true;
            }

            return (ServerPlayer) (Object) this;
        } else {
            PortalInfo portalinfo =
                    teleporter.getPortalInfo(
                            (ServerPlayer) (Object) this, server, this::findDimensionEntryPoint);
            if (portalinfo != null) {
                if (((PortalInfoBridge) portalinfo).bridge$getWorld() != null) {
                    server = ((PortalInfoBridge) portalinfo).bridge$getWorld();
                }
                ServerLevel[] exitWorld = new ServerLevel[] {server};
                LevelData iworldinfo = server.getLevelData();
                this.connection.send(
                        new ClientboundRespawnPacket(
                                server.dimensionTypeId(),
                                server.dimension(),
                                BiomeManager.obfuscateSeed(server.getSeed()),
                                this.gameMode.getGameModeForPlayer(),
                                this.gameMode.getPreviousGameModeForPlayer(),
                                server.isDebug(),
                                server.isFlat(),
                                (byte) 3,
                                this.getLastDeathLocation(),
                                this.getPortalCooldown()));
                this.connection.send(
                        new ClientboundChangeDifficultyPacket(
                                iworldinfo.getDifficulty(), iworldinfo.isDifficultyLocked()));
                PlayerList playerlist = this.server.getPlayerList();
                playerlist.sendPlayerPermissionLevel((ServerPlayer) (Object) this);
                this.serverLevel()
                        .removePlayerImmediately(
                                (ServerPlayer) (Object) this,
                                Entity.RemovalReason.CHANGED_DIMENSION);
                this.revive();
                Entity e =
                        teleporter.placeEntity(
                                (ServerPlayer) (Object) this,
                                serverworld,
                                exitWorld[0],
                                this.getYRot(),
                                spawnPortal -> {
                                    // Forge: Start vanilla logic
                                    serverworld.getProfiler().push("moving");
                                    if (exitWorld[0] != null) {
                                        if (registrykey == LevelStem.OVERWORLD
                                                && ((WorldBridge) exitWorld[0]).bridge$getTypeKey()
                                                        == LevelStem.NETHER) {
                                            this.enteredNetherPosition = this.position();
                                        } else if (spawnPortal
                                                && ((WorldBridge) exitWorld[0]).bridge$getTypeKey()
                                                        == LevelStem.END
                                                && (((PortalInfoBridge) portalinfo)
                                                                        .bridge$getPortalEventInfo()
                                                                == null
                                                        || ((PortalInfoBridge) portalinfo)
                                                                .bridge$getPortalEventInfo()
                                                                .getCanCreatePortal())) {
                                            this.createEndPlatform(
                                                    exitWorld[0],
                                                    BlockPos.containing(portalinfo.pos));
                                        }
                                    }

                                    Location enter = this.getBukkitEntity().getLocation();
                                    Location exit =
                                            exitWorld[0] == null
                                                    ? null
                                                    : new Location(
                                                            ((WorldBridge) exitWorld[0])
                                                                    .bridge$getWorld(),
                                                            portalinfo.pos.x,
                                                            portalinfo.pos.y,
                                                            portalinfo.pos.z,
                                                            portalinfo.yRot,
                                                            portalinfo.xRot);
                                    if (this.luminara$teleportDestination != null) {
                                        exit = this.luminara$teleportDestination.clone();
                                    } else {
                                        PlayerTeleportEvent tpEvent =
                                                new PlayerTeleportEvent(
                                                        this.getBukkitEntity(), enter, exit, cause);
                                        Bukkit.getServer().getPluginManager().callEvent(tpEvent);
                                        if (tpEvent.isCancelled() || tpEvent.getTo() == null)
                                            return null;
                                        exit = tpEvent.getTo();
                                    }
                                    serverworld.getProfiler().pop();
                                    serverworld.getProfiler().push("placing");

                                    this.isChangingDimension = true;
                                    ServerLevel newWorld =
                                            ((CraftWorld) exit.getWorld()).getHandle();
                                    if (newWorld != exitWorld[0]) {
                                        exitWorld[0] = newWorld;
                                        LevelData newWorldInfo = exitWorld[0].getLevelData();
                                        this.connection.send(
                                                new ClientboundRespawnPacket(
                                                        exitWorld[0].dimensionTypeId(),
                                                        exitWorld[0].dimension(),
                                                        BiomeManager.obfuscateSeed(
                                                                exitWorld[0].getSeed()),
                                                        this.gameMode.getGameModeForPlayer(),
                                                        this.gameMode
                                                                .getPreviousGameModeForPlayer(),
                                                        exitWorld[0].isDebug(),
                                                        exitWorld[0].isFlat(),
                                                        (byte) 3,
                                                        this.getLastDeathLocation(),
                                                        this.getPortalCooldown()));
                                        this.connection.send(
                                                new ClientboundChangeDifficultyPacket(
                                                        newWorldInfo.getDifficulty(),
                                                        newWorldInfo.isDifficultyLocked()));
                                    }

                                    this.setServerLevel(exitWorld[0]);
                                    exitWorld[0].addDuringPortalTeleport(
                                            (ServerPlayer) (Object) this);

                                    Set<RelativeMovement> relativeArguments =
                                            this.luminara$teleportRelativeArguments == null
                                                    ? Collections.emptySet()
                                                    : this.luminara$teleportRelativeArguments;
                                    ((ServerPlayNetHandlerBridge) this.connection)
                                            .bridge$internalTeleport(
                                                    exit.getX(),
                                                    exit.getY(),
                                                    exit.getZ(),
                                                    exit.getYaw(),
                                                    exit.getPitch(),
                                                    relativeArguments);
                                    this.connection.resetPosition();

                                    serverworld.getProfiler().pop();
                                    this.triggerDimensionChangeTriggers(exitWorld[0]);
                                    return (ServerPlayer)
                                            (Object)
                                                    this; // forge: this is part of the ITeleporter
                                                          // patch
                                }); // Forge: End vanilla logic
                if (e == null) {
                    serverworld.addDuringPortalTeleport((ServerPlayer) (Object) this);
                    return (ServerPlayer) (Object) this;
                } else if (e != (Object) this) {
                    throw new IllegalArgumentException(
                            String.format(
                                    "Teleporter %s returned not the player entity but instead %s,"
                                        + " expected PlayerEntity %s",
                                    teleporter, e, this));
                }

                this.gameMode.setLevel(exitWorld[0]);
                this.connection.send(new ClientboundPlayerAbilitiesPacket(this.getAbilities()));
                playerlist.sendLevelInfo((ServerPlayer) (Object) this, exitWorld[0]);
                playerlist.sendAllPlayerInfo((ServerPlayer) (Object) this);

                for (MobEffectInstance effectinstance : this.getActiveEffects()) {
                    this.connection.send(
                            new ClientboundUpdateMobEffectPacket(this.getId(), effectinstance));
                }

                if (teleporter.playTeleportSound(
                        (ServerPlayer) (Object) this, serverworld, exitWorld[0])) {
                    this.connection.send(
                            new ClientboundLevelEventPacket(1032, BlockPos.ZERO, 0, false));
                }
                this.lastSentExp = -1;
                this.lastSentHealth = -1.0F;
                this.lastSentFood = -1;
                ForgeEventFactory.firePlayerChangedDimensionEvent(
                        (ServerPlayer) (Object) this,
                        serverworld.dimension(),
                        exitWorld[0].dimension());
                PlayerChangedWorldEvent changeEvent =
                        new PlayerChangedWorldEvent(
                                this.getBukkitEntity(),
                                ((WorldBridge) serverworld).bridge$getWorld());
                Bukkit.getPluginManager().callEvent(changeEvent);
            }

            return (ServerPlayer) (Object) this;
        }
    }

    @Override
    protected CraftPortalEvent callPortalEvent(
            Entity entity,
            ServerLevel exitWorldServer,
            PositionImpl exitPosition,
            PlayerTeleportEvent.TeleportCause cause,
            int searchRadius,
            int creationRadius) {
        Location enter = this.getBukkitEntity().getLocation();
        Location exit =
                new Location(
                        ((WorldBridge) exitWorldServer).bridge$getWorld(),
                        exitPosition.x(),
                        exitPosition.y(),
                        exitPosition.z(),
                        this.getYRot(),
                        this.getXRot());
        PlayerPortalEvent event =
                new PlayerPortalEvent(
                        this.getBukkitEntity(), enter, exit, cause, 128, true, creationRadius);
        Bukkit.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled() || event.getTo() == null || event.getTo().getWorld() == null) {
            return null;
        }
        return new CraftPortalEvent(event);
    }

    @Override
    protected Optional<BlockUtil.FoundRectangle> getExitPortal(
            ServerLevel worldserver,
            BlockPos blockposition,
            boolean flag,
            WorldBorder worldborder,
            int searchRadius,
            boolean canCreatePortal,
            int createRadius) {
        Optional<BlockUtil.FoundRectangle> optional =
                super.getExitPortal(
                        worldserver,
                        blockposition,
                        flag,
                        worldborder,
                        searchRadius,
                        canCreatePortal,
                        createRadius);
        if (optional.isPresent() || !canCreatePortal) {
            return optional;
        }
        Direction.Axis enumdirection_enumaxis =
                this.level()
                        .getBlockState(this.portalEntrancePos)
                        .getOptionalValue(NetherPortalBlock.AXIS)
                        .orElse(Direction.Axis.X);
        Optional<BlockUtil.FoundRectangle> optional1 =
                ((TeleporterBridge) worldserver.getPortalForcer())
                        .bridge$createPortal(
                                blockposition,
                                enumdirection_enumaxis,
                                (ServerPlayer) (Object) this,
                                createRadius);
        if (!optional1.isPresent()) {
            //  LOGGER.error("Unable to create a portal, likely target out of worldborder");
        }
        return optional1;
    }

    @Inject(method = "createEndPlatform", at = @At("HEAD"))
    private void arclight$playerCreatePortalBegin(
            ServerLevel level, BlockPos pos, CallbackInfo ci) {
        arclight$populator = new BlockStateListPopulator(level);
    }

    @Redirect(
            method = "createEndPlatform",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean arclight$playerCreatePortal(
            ServerLevel instance, BlockPos pos, BlockState blockState) {
        return arclight$populator.setBlock(pos, blockState, 3);
    }

    @Inject(method = "createEndPlatform", at = @At("RETURN"))
    private void arclight$playerCreatePortalEnd(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        var blockList = arclight$populator;
        arclight$populator = null;
        var portalEvent =
                new PortalCreateEvent(
                        (List<org.bukkit.block.BlockState>) (List) blockList.getList(),
                        ((WorldBridge) level).bridge$getWorld(),
                        this.getBukkitEntity(),
                        PortalCreateEvent.CreateReason.END_PLATFORM);
        Bukkit.getPluginManager().callEvent(portalEvent);
        if (!portalEvent.isCancelled()) {
            blockList.updateList();
        }
    }

    private Either<Player.BedSleepingProblem, Unit> getBedResult(
            BlockPos blockposition, Direction enumdirection) {
        if (!this.isSleeping() && this.isAlive()) {
            if (!this.level().dimensionType().natural()
                    || !this.level().dimensionType().bedWorks()) {
                return Either.left(Player.BedSleepingProblem.NOT_POSSIBLE_HERE);
            }
            if (!this.bedInRange(blockposition, enumdirection)) {
                return Either.left(Player.BedSleepingProblem.TOO_FAR_AWAY);
            }
            if (this.bedBlocked(blockposition, enumdirection)) {
                return Either.left(Player.BedSleepingProblem.OBSTRUCTED);
            }
            this.setRespawnPosition(
                    this.level().dimension(),
                    blockposition,
                    this.getYRot(),
                    false,
                    true,
                    PlayerSpawnChangeEvent.Cause.BED);
            if (this.level().isDay()) {
                return Either.left(Player.BedSleepingProblem.NOT_POSSIBLE_NOW);
            }
            if (!this.isCreative()) {
                double d0 = 8.0;
                double d1 = 5.0;
                Vec3 vec3d = Vec3.atBottomCenterOf(blockposition);
                List<Monster> list =
                        this.level()
                                .getEntitiesOfClass(
                                        Monster.class,
                                        new AABB(
                                                vec3d.x() - 8.0,
                                                vec3d.y() - 5.0,
                                                vec3d.z() - 8.0,
                                                vec3d.x() + 8.0,
                                                vec3d.y() + 5.0,
                                                vec3d.z() + 8.0),
                                        entitymonster ->
                                                entitymonster.isPreventingPlayerRest(
                                                        (ServerPlayer) (Object) this));
                if (!list.isEmpty()) {
                    return Either.left(Player.BedSleepingProblem.NOT_SAFE);
                }
            }
            return Either.right(Unit.INSTANCE);
        }
        return Either.left(Player.BedSleepingProblem.OTHER_PROBLEM);
    }

    @Redirect(
            method = "startSleepInBed",
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            target =
                                    "Lcom/mojang/datafixers/util/Either;left(Ljava/lang/Object;)Lcom/mojang/datafixers/util/Either;"))
    private <L, R> Either<L, R> arclight$failSleep(L value, BlockPos pos) {
        Either<L, R> either = Either.left(value);
        return arclight$fireBedEvent(either, pos);
    }

    @Redirect(
            method = "startSleepInBed",
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            target =
                                    "Lcom/mojang/datafixers/util/Either;ifRight(Ljava/util/function/Consumer;)Lcom/mojang/datafixers/util/Either;"))
    private <L, R> Either<L, R> arclight$successSleep(
            Either<L, R> either, Consumer<? super R> consumer, BlockPos pos) {
        return arclight$fireBedEvent(either, pos).ifRight(consumer);
    }

    @Inject(
            method = "startSleepInBed",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V"))
    private void arclight$bedCause(
            BlockPos p_9115_, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        this.bridge$pushChangeSpawnCause(PlayerSpawnChangeEvent.Cause.BED);
    }

    @SuppressWarnings("unchecked")
    private <L, R> Either<L, R> arclight$fireBedEvent(Either<L, R> e, BlockPos pos) {
        Either<Player.BedSleepingProblem, Unit> either =
                (Either<Player.BedSleepingProblem, Unit>) e;
        if (either.left().orElse(null) == Player.BedSleepingProblem.OTHER_PROBLEM) {
            return (Either<L, R>) either;
        } else {
            if (arclight$forceSleep) {
                either = Either.right(Unit.INSTANCE);
            }
            return (Either<L, R>)
                    CraftEventFactory.callPlayerBedEnterEvent(
                            (ServerPlayer) (Object) this, pos, either);
        }
    }

    @Inject(method = "stopSleepInBed", cancellable = true, at = @At(value = "HEAD"))
    private void arclight$wakeupOutBed(boolean flag, boolean flag1, CallbackInfo ci) {
        if (!this.isSleeping()) {
            ci.cancel();
            return;
        }
        CraftPlayer player = this.getBukkitEntity();
        BlockPos bedPosition = this.getSleepingPos().orElse(null);

        org.bukkit.block.Block bed;
        if (bedPosition != null) {
            bed = CraftBlock.at(this.level(), bedPosition);
        } else {
            bed = player.getLocation().getBlock();
        }

        PlayerBedLeaveEvent event = new PlayerBedLeaveEvent(player, bed, true);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            ci.cancel();
        } else {
            if (this.connection != null) {
                ((ServerPlayNetHandlerBridge) this.connection)
                        .bridge$pushTeleportCause(PlayerTeleportEvent.TeleportCause.EXIT_BED);
            }
        }
    }

    public int nextContainerCounter() {
        this.shadow$nextContainerCounter();
        return this.containerCounter;
    }

    @Redirect(
            method = "openMenu",
            require = 1,
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/server/level/ServerPlayer;closeContainer()V"))
    private void arclight$skipSwitch(ServerPlayer serverPlayer) {}

    @Inject(
            method = "openMenu",
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILHARD,
            at =
                    @At(
                            value = "INVOKE_ASSIGN",
                            target =
                                    "Lnet/minecraft/world/MenuProvider;createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private void arclight$invOpen(
            MenuProvider itileinventory,
            CallbackInfoReturnable<OptionalInt> cir,
            AbstractContainerMenu container) {
        if (container != null) {
            ((ContainerBridge) container).bridge$setTitle(itileinventory.getDisplayName());
            boolean cancelled = false;
            ArclightCaptures.captureContainerOwner((ServerPlayer) (Object) this);
            container =
                    CraftEventFactory.callInventoryOpenEvent(
                            (ServerPlayer) (Object) this, container, cancelled);
            ArclightCaptures.resetContainerOwner();
            if (container == null && !cancelled) {
                if (itileinventory instanceof Container) {
                    ((Container) itileinventory).stopOpen((ServerPlayer) (Object) this);
                } else if (ChestBlockDoubleInventoryHacks.isInstance(itileinventory)) {
                    ChestBlockDoubleInventoryHacks.get(itileinventory)
                            .stopOpen((ServerPlayer) (Object) this);
                }
                cir.setReturnValue(OptionalInt.empty());
            }
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void openHorseInventory(
            final AbstractHorse entityhorseabstract, final Container iinventory) {
        this.nextContainerCounter();
        AbstractContainerMenu container =
                new HorseInventoryMenu(
                        this.containerCounter,
                        this.getInventory(),
                        iinventory,
                        entityhorseabstract);
        ((ContainerBridge) container).bridge$setTitle(entityhorseabstract.getDisplayName());
        container =
                CraftEventFactory.callInventoryOpenEvent((ServerPlayer) (Object) this, container);
        if (container == null) {
            iinventory.stopOpen((ServerPlayer) (Object) this);
            return;
        }
        if (this.containerMenu != this.inventoryMenu) {
            this.closeContainer();
        }
        this.connection.send(
                new ClientboundHorseScreenOpenPacket(
                        this.containerCounter,
                        iinventory.getContainerSize(),
                        entityhorseabstract.getId()));
        this.containerMenu = container;
        this.initMenu(this.containerMenu);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                new net.minecraftforge.event.entity.player.PlayerContainerEvent.Open(
                        (ServerPlayer) (Object) this, this.containerMenu));
    }

    @Inject(method = "doCloseContainer", at = @At("HEAD"))
    private void arclight$invClose(CallbackInfo ci) {
        if (this.containerMenu != this.inventoryMenu
                && !((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                this)
                        .bridge$isClosingContainerWithReason()) {
            var old = ArclightCaptures.getContainerOwner();
            ArclightCaptures.captureContainerOwner((ServerPlayer) (Object) this);
            CraftEventFactory.handleInventoryCloseEvent((ServerPlayer) (Object) this);
            ArclightCaptures.captureContainerOwner(old);
        }
    }

    @Inject(
            method = "setPlayerInput",
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;setShiftKeyDown(Z)V"))
    private void arclight$toggleSneak(
            float p_8981_, float p_8982_, boolean p_8983_, boolean shift, CallbackInfo ci) {
        if (shift != this.isShiftKeyDown()) {
            PlayerToggleSneakEvent event =
                    new PlayerToggleSneakEvent(this.getBukkitEntity(), shift);
            Bukkit.getPluginManager().callEvent(event);

            if (event.isCancelled()) {
                ci.cancel();
            }
        }
    }

    @Redirect(
            method = "awardStat",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/scores/Scoreboard;forAllObjectives(Lnet/minecraft/world/scores/criteria/ObjectiveCriteria;Ljava/lang/String;Ljava/util/function/Consumer;)V"))
    private void arclight$addStats(
            Scoreboard scoreboard,
            ObjectiveCriteria p_197893_1_,
            String p_197893_2_,
            Consumer<Score> p_197893_3_) {
        ((CraftScoreboardManager) Bukkit.getScoreboardManager())
                .getScoreboardScores(p_197893_1_, p_197893_2_, p_197893_3_);
    }

    @Redirect(
            method = "resetStat",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/scores/Scoreboard;forAllObjectives(Lnet/minecraft/world/scores/criteria/ObjectiveCriteria;Ljava/lang/String;Ljava/util/function/Consumer;)V"))
    private void arclight$takeStats(
            Scoreboard scoreboard,
            ObjectiveCriteria p_197893_1_,
            String p_197893_2_,
            Consumer<Score> p_197893_3_) {
        ((CraftScoreboardManager) Bukkit.getScoreboardManager())
                .getScoreboardScores(p_197893_1_, p_197893_2_, p_197893_3_);
    }

    @Inject(method = "resetSentInfo", at = @At("HEAD"))
    private void arclight$setExpUpdate(CallbackInfo ci) {
        this.lastSentExp = -1;
    }

    @Inject(method = "updateOptions", at = @At("HEAD"))
    private void arclight$settingChange(
            ServerboundClientInformationPacket packetIn, CallbackInfo ci) {
        if (this.getMainArm() != packetIn.mainHand()) {
            PlayerChangedMainHandEvent event =
                    new PlayerChangedMainHandEvent(
                            this.getBukkitEntity(),
                            this.getMainArm() == HumanoidArm.LEFT ? MainHand.LEFT : MainHand.RIGHT);
            Bukkit.getPluginManager().callEvent(event);
        }
        if (!this.language.equals(packetIn.language())) {
            PlayerLocaleChangeEvent event2 =
                    new PlayerLocaleChangeEvent(this.getBukkitEntity(), packetIn.language());
            Bukkit.getPluginManager().callEvent(event2);
        }
        this.locale = packetIn.language();
        this.clientViewDistance = packetIn.viewDistance();
    }

    @Inject(
            method = "setCamera",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z"))
    private void arclight$spectatorReason(Entity entityToSpectate, CallbackInfo ci) {
        this.bridge$pushChangeDimensionCause(PlayerTeleportEvent.TeleportCause.SPECTATE);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    @Nullable
    public Component getTabListDisplayName() {
        if (this.listName != null) {
            return this.listName;
        }
        if (!this.hasTabListName) {
            this.tabListDisplayName =
                    net.minecraftforge.event.ForgeEventFactory.getPlayerTabListDisplayName(
                            (ServerPlayer) (Object) this);
            this.hasTabListName = true;
        }
        return tabListDisplayName;
    }

    @Inject(
            method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V",
            cancellable = true,
            at =
                    @At(
                            value = "INVOKE",
                            shift = At.Shift.AFTER,
                            target = "Lnet/minecraft/server/level/ServerPlayer;stopRiding()V"))
    private void arclight$handleBy(
            ServerLevel world,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            CallbackInfo ci) {
        PlayerTeleportEvent.TeleportCause cause =
                arclight$cause == null ? PlayerTeleportEvent.TeleportCause.UNKNOWN : arclight$cause;
        arclight$cause = null;
        this.getBukkitEntity()
                .teleport(
                        new Location(((WorldBridge) world).bridge$getWorld(), x, y, z, yaw, pitch),
                        cause);
        ci.cancel();
    }

    public void teleportTo(
            ServerLevel worldserver,
            double d0,
            double d1,
            double d2,
            float f,
            float f1,
            PlayerTeleportEvent.TeleportCause cause) {
        bridge$pushChangeDimensionCause(cause);
        teleportTo(worldserver, d0, d1, d2, f, f1);
    }

    public CraftPlayer getBukkitEntity() {
        return (CraftPlayer) ((InternalEntityBridge) this).internal$getBukkitEntity();
    }

    @Override
    public CraftPlayer bridge$getBukkitEntity() {
        return (CraftPlayer) ((InternalEntityBridge) this).internal$getBukkitEntity();
    }

    @Override
    public void bridge$pushChangeDimensionCause(PlayerTeleportEvent.TeleportCause cause) {
        arclight$cause = cause;
    }

    @Override
    public Optional<PlayerTeleportEvent.TeleportCause> bridge$getTeleportCause() {
        try {
            return Optional.ofNullable(arclight$cause);
        } finally {
            arclight$cause = null;
        }
    }

    public long getPlayerTime() {
        if (this.relativeTime) {
            return this.level().getDayTime() + this.timeOffset;
        }
        return (this.level().getDayTime() - (this.level().getDayTime() % 24000L) + this.timeOffset);
    }

    public WeatherType getPlayerWeather() {
        return this.weather;
    }

    public void setPlayerWeather(WeatherType type, boolean plugin) {
        if (!plugin && this.weather != null) {
            return;
        }
        if (plugin) {
            this.weather = type;
        }
        if (type == WeatherType.DOWNFALL) {
            this.connection.send(
                    new ClientboundGameEventPacket(ClientboundGameEventPacket.STOP_RAINING, 0.0f));
        } else {
            this.connection.send(
                    new ClientboundGameEventPacket(ClientboundGameEventPacket.START_RAINING, 0.0f));
        }
    }

    public void updateWeather(float oldRain, float newRain, float oldThunder, float newThunder) {
        if (this.weather == null) {
            if (oldRain != newRain) {
                this.connection.send(
                        new ClientboundGameEventPacket(
                                ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, newRain));
            }
        } else if (this.pluginRainPositionPrevious != this.pluginRainPosition) {
            this.connection.send(
                    new ClientboundGameEventPacket(
                            ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, this.pluginRainPosition));
        }
        if (oldThunder != newThunder) {
            if (this.weather == WeatherType.DOWNFALL || this.weather == null) {
                this.connection.send(
                        new ClientboundGameEventPacket(
                                ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, newThunder));
            } else {
                this.connection.send(
                        new ClientboundGameEventPacket(
                                ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, 0.0f));
            }
        }
    }

    public void tickWeather() {
        if (this.weather == null) {
            return;
        }
        this.pluginRainPositionPrevious = this.pluginRainPosition;
        if (this.weather == WeatherType.DOWNFALL) {
            this.pluginRainPosition += (float) 0.01;
        } else {
            this.pluginRainPosition -= (float) 0.01;
        }
        this.pluginRainPosition = Mth.clamp(this.pluginRainPosition, 0.0f, 1.0f);
    }

    public void resetPlayerWeather() {
        this.weather = null;
        this.setPlayerWeather(
                this.level().getLevelData().isRaining() ? WeatherType.DOWNFALL : WeatherType.CLEAR,
                false);
    }

    @Override
    public String toString() {
        return (super.toString()
                + "("
                + this.getScoreboardName()
                + " at "
                + this.getX()
                + ","
                + this.getY()
                + ","
                + this.getZ()
                + ")");
    }

    public void forceSetPositionRotation(double x, double y, double z, float yaw, float pitch) {
        this.moveTo(x, y, z, yaw, pitch);
        this.connection.resetPosition();
    }

    @Override
    public boolean isImmobile() {
        return super.isImmobile() || !this.getBukkitEntity().isOnline();
    }

    @Override
    public void bridge$pushChangeSpawnCause(PlayerSpawnChangeEvent.Cause cause) {
        this.arclight$spawnChangeCause = cause;
    }

    public void setRespawnPosition(
            ResourceKey<Level> p_9159_,
            @Nullable BlockPos p_9160_,
            float p_9161_,
            boolean p_9162_,
            boolean p_9163_,
            PlayerSpawnChangeEvent.Cause cause) {
        arclight$spawnChangeCause = cause;
        this.setRespawnPosition(p_9159_, p_9160_, p_9161_, p_9162_, p_9163_);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void setRespawnPosition(
            ResourceKey<Level> p_9159_,
            @Nullable BlockPos p_9160_,
            float p_9161_,
            boolean p_9162_,
            boolean p_9163_) {
        if (ForgeEventFactory.onPlayerSpawnSet(
                (ServerPlayer) (Object) this,
                p_9160_ == null ? Level.OVERWORLD : p_9159_,
                p_9160_,
                p_9162_)) return;
        var cause =
                arclight$spawnChangeCause == null
                        ? PlayerSpawnChangeEvent.Cause.UNKNOWN
                        : arclight$spawnChangeCause;
        arclight$spawnChangeCause = null;
        var newWorld = this.server.getLevel(p_9159_);
        Location newSpawn =
                p_9160_ != null
                        ? new Location(
                                ((ServerWorldBridge) newWorld).bridge$getWorld(),
                                p_9160_.getX(),
                                p_9160_.getY(),
                                p_9160_.getZ(),
                                p_9161_,
                                0)
                        : null;

        PlayerSpawnChangeEvent event =
                new PlayerSpawnChangeEvent(this.getBukkitEntity(), newSpawn, p_9162_, cause);
        Bukkit.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }
        newSpawn = event.getNewSpawn();
        p_9162_ = event.isForced();

        if (newSpawn != null) {
            p_9159_ = ((CraftWorld) newSpawn.getWorld()).getHandle().dimension();
            p_9160_ = BlockPos.containing(newSpawn.getX(), newSpawn.getY(), newSpawn.getZ());
            p_9161_ = newSpawn.getYaw();
        } else {
            p_9159_ = Level.OVERWORLD;
            p_9160_ = null;
            p_9161_ = 0.0F;
        }

        if (p_9160_ != null) {
            boolean flag =
                    p_9160_.equals(this.respawnPosition) && p_9159_.equals(this.respawnDimension);
            if (p_9163_ && !flag) {
                this.sendSystemMessage(Component.translatable("block.minecraft.set_spawn"));
            }

            this.respawnPosition = p_9160_;
            this.respawnDimension = p_9159_;
            this.respawnAngle = p_9161_;
            this.respawnForced = p_9162_;
        } else {
            this.respawnPosition = null;
            this.respawnDimension = Level.OVERWORLD;
            this.respawnAngle = 0.0F;
            this.respawnForced = false;
        }
    }

    @Override
    public Scoreboard getScoreboard() {
        return this.getBukkitEntity().getScoreboard().getHandle();
    }

    public void reset() {
        float exp = 0.0f;
        if (((org.craftamethyst.luminara.common.bridge.core.entity.player
                                .ServerPlayerPaperStateBridge)
                        this)
                .bridge$getKeepLevel()) {
            exp = this.experienceProgress;
            ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                    .ServerPlayerPaperStateBridge)
                            this)
                    .bridge$setNewTotalExp(this.totalExperience);
            ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                    .ServerPlayerPaperStateBridge)
                            this)
                    .bridge$setNewLevel(this.experienceLevel);
        }
        this.setHealth(this.getMaxHealth());
        this.stopUsingItem();
        this.setRemainingFireTicks(0);
        this.resetFallDistance();
        this.foodData = new FoodData();
        ((FoodStatsBridge) this.foodData).bridge$setEntityHuman((ServerPlayer) (Object) this);
        this.experienceLevel =
                ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                this)
                        .bridge$getNewLevel();
        this.totalExperience =
                ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                this)
                        .bridge$getNewTotalExp();
        this.experienceProgress = 0.0f;
        this.deathTime = 0;
        this.setArrowCount(0, true);
        this.removeAllEffects(EntityPotionEffectEvent.Cause.DEATH);
        this.effectsDirty = true;
        this.containerMenu = this.inventoryMenu;
        this.lastHurtByPlayer = null;
        this.lastHurtByMob = null;
        this.combatTracker = new CombatTracker((ServerPlayer) (Object) this);
        this.lastSentExp = -1;
        if (((org.craftamethyst.luminara.common.bridge.core.entity.player
                                .ServerPlayerPaperStateBridge)
                        this)
                .bridge$getKeepLevel()) {
            this.experienceProgress = exp;
        } else {
            this.giveExperiencePoints(
                    ((org.craftamethyst.luminara.common.bridge.core.entity.player
                                            .ServerPlayerPaperStateBridge)
                                    this)
                            .bridge$getNewExp());
        }
        ((org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerPaperStateBridge)
                        this)
                .bridge$setKeepLevel(false);
        this.setDeltaMovement(0, 0, 0);
    }

    @Override
    public boolean bridge$isMovementBlocked() {
        return isImmobile();
    }

    @Override
    public void bridge$setCompassTarget(Location location) {
        this.compassTarget = location;
    }

    @Override
    public boolean bridge$isJoining() {
        return joining;
    }

    @Override
    public void bridge$reset() {
        reset();
    }

    @Override
    public void bridge$sendActionBar(net.kyori.adventure.text.Component message) {
        net.minecraft.network.chat.Component vanillaComponent =
                org.craftamethyst.luminara.common.adventure.PaperAdventure.asVanilla(message);
        this.connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                        vanillaComponent));
    }

    @Override
    public void bridge$sendTitle(net.kyori.adventure.title.Title title) {
        net.kyori.adventure.title.Title.Times times = title.times();
        if (times != null) {
            this.connection.send(
                    new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(
                            (int) times.fadeIn().toMillis() / 50,
                            (int) times.stay().toMillis() / 50,
                            (int) times.fadeOut().toMillis() / 50));
        }

        net.minecraft.network.chat.Component titleComponent =
                org.craftamethyst.luminara.common.adventure.PaperAdventure.asVanilla(title.title());
        net.minecraft.network.chat.Component subtitleComponent =
                org.craftamethyst.luminara.common.adventure.PaperAdventure.asVanilla(
                        title.subtitle());

        this.connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                        titleComponent));
        this.connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                        subtitleComponent));
    }

    @Override
    public int bridge$getPing() {
        return ((ServerPlayNetHandlerBridge) this.connection).bridge$getLatency();
    }

    @Override
    public void bridge$updateCommands() {
        this.server.getCommands().sendCommands((ServerPlayer) (Object) this);
    }
}
