package org.craftamethyst.luminara.common.mixin.core.server.management;

import net.minecraft.core.BlockPos;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetSimulationDistancePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.PlayerDataStorage;
import net.minecraft.world.phys.Vec3;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.util.CraftChatMessage;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSpawnChangeEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.network.play.ServerPlayNetHandlerBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.craftamethyst.luminara.common.mod.server.PaperSchedulerHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin_Fabric
        implements org.craftamethyst.luminara.common.bridge.core.server.management
                .PlayerListPaperBridge {
    @Unique
    private static final Map<Connection, AsyncPlayerPreLoginEvent> ARCLIGHT$PRE_LOGIN_EVENTS =
            new ConcurrentHashMap<>();

    @Unique
    private static final java.util.Set<Connection> ARCLIGHT$PENDING_PRE_LOGINS =
            ConcurrentHashMap.newKeySet();

    @Inject(method = "placeNewPlayer", at = @At("HEAD"), cancellable = true)
    private void arclight$playerLogin(Connection connection, ServerPlayer player, CallbackInfo ci) {
        AsyncPlayerPreLoginEvent preLogin = ARCLIGHT$PRE_LOGIN_EVENTS.remove(connection);
        if (preLogin == null) {
            if (!connection.isConnected() || !ARCLIGHT$PENDING_PRE_LOGINS.add(connection)) {
                ci.cancel();
                return;
            }
            SocketAddress socketAddress = connection.getRemoteAddress();
            InetAddress address =
                    socketAddress instanceof InetSocketAddress inetSocketAddress
                            ? inetSocketAddress.getAddress()
                            : null;
            CompletableFuture.supplyAsync(
                            () -> {
                                var event =
                                        new AsyncPlayerPreLoginEvent(
                                                player.getGameProfile().getName(),
                                                address,
                                                player.getUUID());
                                Bukkit.getPluginManager().callEvent(event);
                                return event;
                            })
                    .orTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .whenComplete(
                            (event, failure) -> {
                                Runnable completion =
                                        () -> {
                                            ARCLIGHT$PENDING_PRE_LOGINS.remove(connection);
                                            if (!connection.isConnected()
                                                    || !this.server.isRunning()
                                                    || this.server.isStopped()) {
                                                return;
                                            }
                                            if (failure != null) {
                                                Bukkit.getLogger()
                                                        .log(
                                                                java.util.logging.Level.SEVERE,
                                                                "Async pre-login processing failed",
                                                                failure);
                                                Component message =
                                                        Component.literal(
                                                                "Unable to complete login.");
                                                connection.send(
                                                        new net.minecraft.network.protocol.login
                                                                .ClientboundLoginDisconnectPacket(
                                                                message));
                                                connection.disconnect(message);
                                                return;
                                            }
                                            ARCLIGHT$PRE_LOGIN_EVENTS.put(connection, event);
                                            ((PlayerList) (Object) this)
                                                    .placeNewPlayer(connection, player);
                                        };
                                try {
                                    this.server.execute(completion);
                                } catch (java.util.concurrent.RejectedExecutionException rejected) {
                                    ARCLIGHT$PENDING_PRE_LOGINS.remove(connection);
                                    if (connection.isConnected()) {
                                        connection.disconnect(
                                                Component.literal("Server is shutting down."));
                                    }
                                }
                            });
            ci.cancel();
            return;
        }

        SocketAddress socketAddress = connection.getRemoteAddress();
        InetAddress address =
                socketAddress instanceof InetSocketAddress inetSocketAddress
                        ? inetSocketAddress.getAddress()
                        : null;
        if (preLogin.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            connection.disconnect(CraftChatMessage.fromStringOrNull(preLogin.getKickMessage()));
            ci.cancel();
            return;
        }

        var craftPlayer = ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity();
        var login = new PlayerLoginEvent(craftPlayer, "", address, address);
        Bukkit.getPluginManager().callEvent(login);
        if (login.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            connection.disconnect(CraftChatMessage.fromStringOrNull(login.getKickMessage()));
            ci.cancel();
        }
    }

    @Inject(
            method = "remove(Lnet/minecraft/server/level/ServerPlayer;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;removePlayerImmediately(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
                            shift = At.Shift.AFTER))
    private void luminara$retirePlayerScheduler(ServerPlayer player, CallbackInfo ci) {
        PaperSchedulerHooks.retireEntityScheduler(player);
    }

    @Inject(
            method = "remove(Lnet/minecraft/server/level/ServerPlayer;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/players/PlayerList;save(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void arclight$playerQuitPre(ServerPlayer player, CallbackInfo ci) {
        if (player.inventoryMenu != player.containerMenu) {
            ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity().closeInventory();
        }
        String quitMessage =
                org.craftamethyst.luminara.common.mod.util.ArclightCaptures.getQuitMessage();
        PlayerQuitEvent event =
                new PlayerQuitEvent(
                        ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity(),
                        quitMessage != null
                                ? quitMessage
                                : "\u00A7e" + player.getScoreboardName() + " left the game");
        Bukkit.getPluginManager().callEvent(event);
        ((ServerPlayerEntityBridge) player)
                .bridge$getBukkitEntity()
                .disconnect(event.getQuitMessage());
        org.craftamethyst.luminara.common.mod.util.ArclightCaptures.captureQuitMessage(
                event.getQuitMessage());
        ArclightServer.get()
                .getScoreboardManager()
                .removePlayer(((ServerPlayerEntityBridge) player).bridge$getBukkitEntity());
    }

    @Shadow @Final private MinecraftServer server;
    @Shadow @Final public List<ServerPlayer> players;
    @Shadow @Final private Map<UUID, ServerPlayer> playersByUUID;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void arclight$loadServer(
            MinecraftServer minecraftServer,
            LayeredRegistryAccess<RegistryLayer> registries,
            PlayerDataStorage playerDataStorage,
            int maxPlayers,
            CallbackInfo ci) {
        if (minecraftServer instanceof DedicatedServer dedicatedServer) {
            ArclightServer.createOrLoad(dedicatedServer, (PlayerList) (Object) this);
        }
    }

    @org.spongepowered.asm.mixin.gen.Invoker("sendPlayerPermissionLevel")
    protected abstract void arclight$invokeSendPlayerPermissionLevel(
            net.minecraft.server.level.ServerPlayer player, int permissionLevel);

    @Override
    public void bridge$sendPlayerPermissionLevel(
            net.minecraft.server.level.ServerPlayer player,
            int permissionLevel,
            boolean recalculatePermissions) {
        if (recalculatePermissions) {
            this.arclight$invokeSendPlayerPermissionLevel(player, permissionLevel);
        } else {
            player.connection.send(
                    new net.minecraft.network.protocol.game.ClientboundEntityEventPacket(
                            player, (byte) (24 + permissionLevel)));
        }
    }

    @Redirect(
            method = "placeNewPlayer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void luminara$playerJoin(
            PlayerList instance,
            Component message,
            boolean overlay,
            Connection connection,
            ServerPlayer player) {
        PlayerJoinEvent event =
                new PlayerJoinEvent(
                        ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity(),
                        CraftChatMessage.fromComponent(message));
        this.players.add(player);
        this.playersByUUID.put(player.getUUID(), player);
        Bukkit.getPluginManager().callEvent(event);
        this.players.remove(player);
        if (!player.connection.connection.isConnected()) return;
        String joinMessage = event.getJoinMessage();
        if (joinMessage != null && !joinMessage.isEmpty()) {
            for (Component line : CraftChatMessage.fromString(joinMessage)) {
                this.server.getPlayerList().broadcastSystemMessage(line, overlay);
            }
        }
    }

    @Unique
    private PlayerRespawnEvent.RespawnReason luminara$respawnReason =
            PlayerRespawnEvent.RespawnReason.DEATH;

    @Override
    public void bridge$respawn(
            ServerPlayer player, boolean conqueredEnd, PlayerRespawnEvent.RespawnReason reason) {
        this.luminara$respawnReason = reason;
        try {
            ((PlayerList) (Object) this).respawn(player, conqueredEnd);
        } finally {
            this.luminara$respawnReason = PlayerRespawnEvent.RespawnReason.DEATH;
        }
    }

    @Overwrite
    public ServerPlayer respawn(ServerPlayer player, boolean keepEverything) {
        BlockPos bed = player.getRespawnPosition();
        float angle = player.getRespawnAngle();
        boolean forced = player.isRespawnForced();
        ServerLevel spawnWorld = this.server.getLevel(player.getRespawnDimension());
        Optional<Vec3> respawnPosition = Optional.empty();
        ServerLevel target = null;
        ServerPlayer respawnedPlayer = player;

        player.stopRiding();
        this.players.remove(player);
        player.serverLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        org.bukkit.World fromWorld =
                ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity().getWorld();
        player.wonGame = false;
        boolean anchorDepleted = false;
        boolean bedSpawn = false;
        Location location = null;
        if (spawnWorld != null) {
            respawnPosition =
                    bed == null
                            ? Optional.empty()
                            : net.minecraft.world.entity.player.Player
                                    .findRespawnPositionAndUseSpawnBlock(
                                            spawnWorld, bed, angle, forced, keepEverything);
            if (respawnPosition.isPresent()) {
                BlockState block = spawnWorld.getBlockState(bed);
                boolean anchor = block.is(Blocks.RESPAWN_ANCHOR);
                Vec3 position = respawnPosition.get();
                float yaw = angle;
                if (block.is(BlockTags.BEDS) || anchor) {
                    Vec3 direction = Vec3.atBottomCenterOf(bed).subtract(position).normalize();
                    yaw =
                            (float)
                                    Mth.wrapDegrees(
                                            Mth.atan2(direction.z, direction.x) * 57.2957763671875
                                                    - 90.0);
                }
                anchorDepleted = !keepEverything && anchor;
                bedSpawn = true;
                location =
                        new Location(
                                ((WorldBridge) spawnWorld).bridge$getWorld(),
                                position.x,
                                position.y,
                                position.z,
                                yaw,
                                0.0F);
            } else if (bed != null) {
                player.connection.send(
                        new ClientboundGameEventPacket(
                                ClientboundGameEventPacket.NO_RESPAWN_BLOCK_AVAILABLE, 0.0F));
                ((ServerPlayerEntityBridge) player)
                        .bridge$pushChangeSpawnCause(PlayerSpawnChangeEvent.Cause.RESET);
                player.setRespawnPosition(Level.OVERWORLD, null, 0.0F, false, false);
            }
        }
        if (location == null) {
            spawnWorld = this.server.getLevel(Level.OVERWORLD);
            bed = ((ServerPlayerEntityBridge) player).bridge$getSpawnPoint(spawnWorld);
            location =
                    new Location(
                            ((WorldBridge) spawnWorld).bridge$getWorld(),
                            bed.getX() + 0.5F,
                            bed.getY() + 0.1F,
                            bed.getZ() + 0.5F);
        }
        PlayerRespawnEvent event =
                new PlayerRespawnEvent(
                        ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity(),
                        location,
                        bedSpawn && !anchorDepleted,
                        anchorDepleted,
                        this.luminara$respawnReason);
        Bukkit.getPluginManager().callEvent(event);
        if (((ServerPlayNetHandlerBridge) player.connection).bridge$isDisconnected()) return player;
        location = event.getRespawnLocation();
        if (!keepEverything) ((ServerPlayerEntityBridge) player).bridge$reset();
        target = ((CraftWorld) location.getWorld()).getHandle();
        player.moveTo(
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch());
        player.connection.resetPosition();
        while (!target.noCollision(player) && player.getY() < target.getMaxBuildHeight())
            player.setPos(player.getX(), player.getY() + 1.0, player.getZ());
        LevelData data = target.getLevelData();
        player.connection.send(
                new ClientboundRespawnPacket(
                        target.dimensionTypeId(),
                        target.dimension(),
                        BiomeManager.obfuscateSeed(target.getSeed()),
                        player.gameMode.getGameModeForPlayer(),
                        player.gameMode.getPreviousGameModeForPlayer(),
                        target.isDebug(),
                        target.isFlat(),
                        (byte) (keepEverything ? 1 : 0),
                        player.getLastDeathLocation(),
                        player.getPortalCooldown()));
        player.connection.send(
                new ClientboundSetChunkCacheRadiusPacket(
                        target.getServer().getPlayerList().getViewDistance()));
        player.connection.send(
                new ClientboundSetSimulationDistancePacket(
                        target.getServer().getPlayerList().getSimulationDistance()));
        player.setServerLevel(target);
        ((ServerPlayNetHandlerBridge) player.connection)
                .bridge$teleport(
                        new Location(
                                ((WorldBridge) target).bridge$getWorld(),
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                player.getYRot(),
                                player.getXRot()));
        player.setShiftKeyDown(false);
        player.connection.send(
                new ClientboundSetDefaultSpawnPositionPacket(
                        target.getSharedSpawnPos(), target.getSharedSpawnAngle()));
        player.connection.send(
                new ClientboundChangeDifficultyPacket(
                        data.getDifficulty(), data.isDifficultyLocked()));
        player.connection.send(
                new ClientboundSetExperiencePacket(
                        player.experienceProgress, player.totalExperience, player.experienceLevel));
        ((PlayerList) (Object) this).sendLevelInfo(player, target);
        ((PlayerList) (Object) this).sendPlayerPermissionLevel(player);
        if (!((ServerPlayNetHandlerBridge) player.connection).bridge$isDisconnected()) {
            ((ServerPlayerEntityBridge) player).bridge$unsetRemoved();
            target.addRespawnedPlayer(respawnedPlayer);
            this.players.add(player);
            this.playersByUUID.put(player.getUUID(), player);
        }
        player.setHealth(player.getHealth());
        if (anchorDepleted)
            player.connection.send(
                    new ClientboundSoundPacket(
                            SoundEvents.RESPAWN_ANCHOR_DEPLETE,
                            SoundSource.BLOCKS,
                            bed.getX(),
                            bed.getY(),
                            bed.getZ(),
                            1.0F,
                            1.0F,
                            target.getRandom().nextLong()));
        ((PlayerList) (Object) this).sendAllPlayerInfo(player);
        player.onUpdateAbilities();
        for (MobEffectInstance effect : player.getActiveEffects())
            player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect));
        player.triggerDimensionChangeTriggers(((CraftWorld) fromWorld).getHandle());
        if (fromWorld != location.getWorld())
            Bukkit.getPluginManager()
                    .callEvent(
                            new PlayerChangedWorldEvent(
                                    ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity(),
                                    fromWorld));
        return player;
    }
}
