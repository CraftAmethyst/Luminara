package org.craftamethyst.luminara.common.mixin.core.entity.player;

import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.level.ServerPlayer;

import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerPaperStateBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerPaperStateMixin implements ServerPlayerPaperStateBridge {
    @Unique private String arclight$legacyDisplayName;
    @Unique private Component arclight$adventureDisplayName;
    @Unique private net.minecraft.network.chat.Component arclight$playerListName;
    @Unique private int arclight$loadViewDistance = Integer.MIN_VALUE;
    @Unique private int arclight$tickViewDistance = Integer.MIN_VALUE;
    @Unique private int arclight$sendViewDistance = Integer.MIN_VALUE;
    @Unique private boolean arclight$fauxSleeping;
    @Unique private long arclight$timeOffset;
    @Unique private boolean arclight$relativeTime = true;
    @Unique private org.bukkit.WeatherType arclight$playerWeather;
    @Unique private long arclight$loginTime = System.currentTimeMillis();
    @Unique private int arclight$newExp;
    @Unique private int arclight$newTotalExp;
    @Unique private int arclight$newLevel;
    @Unique private int arclight$expToDrop;
    @Unique private boolean arclight$keepLevel;

    @Unique
    private net.kyori.adventure.util.TriState arclight$flyingFallDamage =
            net.kyori.adventure.util.TriState.NOT_SET;

    @Unique private double arclight$maxHealthCache = 20.0D;
    @Unique private boolean arclight$queueHealthUpdatePacket;

    @Unique
    private net.minecraft.network.protocol.game.ClientboundSetHealthPacket
            arclight$queuedHealthUpdatePacket;

    @org.spongepowered.asm.mixin.Shadow private boolean seenCredits;
    @Unique private org.bukkit.Location arclight$compassTarget;
    @Unique private boolean arclight$weatherSent;
    @Unique private boolean arclight$lastRaining;
    @Unique private float arclight$lastRainLevel = Float.NaN;
    @Unique private float arclight$lastThunderLevel = Float.NaN;
    @Unique private boolean arclight$closingContainerWithReason;

    @Unique
    private org.bukkit.event.player.PlayerGameModeChangeEvent.Cause arclight$gameModeChangeCause =
            org.bukkit.event.player.PlayerGameModeChangeEvent.Cause.UNKNOWN;

    @Unique private Component arclight$gameModeChangeMessage;
    @Unique private boolean arclight$handlingGameModeChangeEvent;
    @Unique private int arclight$clientViewDistance = Integer.MIN_VALUE;
    @Unique private String arclight$locale;
    @Unique private java.util.Locale arclight$adventureLocale = java.util.Locale.US;
    @Unique private boolean arclight$affectsSpawning = true;

    @Unique
    private final int[] arclight$mobCounts =
            new int[net.minecraft.world.entity.MobCategory.values().length];

    @Unique
    private final int[] arclight$mobBackoffCounts =
            new int[net.minecraft.world.entity.MobCategory.values().length];

    @Override
    public String bridge$getLegacyDisplayName() {
        return this.arclight$legacyDisplayName;
    }

    @Override
    public void bridge$setLegacyDisplayName(String name) {
        this.arclight$legacyDisplayName = name;
    }

    @Override
    public Component bridge$getAdventureDisplayName() {
        Component displayName = this.arclight$adventureDisplayName;
        return displayName != null
                ? displayName
                : Component.text(((ServerPlayer) (Object) this).getScoreboardName());
    }

    @Override
    public void bridge$setAdventureDisplayName(Component name) {
        this.arclight$adventureDisplayName = name;
    }

    @Override
    public net.minecraft.network.chat.Component bridge$getPlayerListName() {
        return this.arclight$playerListName;
    }

    @Override
    public void bridge$setPlayerListName(net.minecraft.network.chat.Component name) {
        this.arclight$playerListName = name;
    }

    @Override
    public int bridge$getLoadViewDistance(int fallback) {
        int distance = this.arclight$loadViewDistance;
        return distance == Integer.MIN_VALUE ? fallback : (distance < 0 ? distance : distance - 1);
    }

    @Override
    public void bridge$setLoadViewDistance(int distance) {
        this.arclight$loadViewDistance = distance;
    }

    @Override
    public int bridge$getTickViewDistance(int fallback) {
        return this.arclight$tickViewDistance == Integer.MIN_VALUE
                ? fallback
                : this.arclight$tickViewDistance;
    }

    @Override
    public void bridge$setTickViewDistance(int distance) {
        this.arclight$tickViewDistance = distance;
    }

    @Override
    public int bridge$getSendViewDistance(int fallback) {
        return this.arclight$sendViewDistance == Integer.MIN_VALUE
                ? fallback
                : this.arclight$sendViewDistance;
    }

    @Override
    public void bridge$setSendViewDistance(int distance) {
        this.arclight$sendViewDistance = distance;
    }

    @Override
    public boolean bridge$hasSeenCredits() {
        return this.seenCredits;
    }

    @Override
    public void bridge$setSeenCredits(boolean value) {
        this.seenCredits = value;
    }

    @Override
    public boolean bridge$isFauxSleeping() {
        return this.arclight$fauxSleeping;
    }

    @Override
    public void bridge$setFauxSleeping(boolean value) {
        this.arclight$fauxSleeping = value;
    }

    @Override
    public long bridge$getTimeOffset() {
        return this.arclight$timeOffset;
    }

    @Override
    public void bridge$setTimeOffset(long value) {
        this.arclight$timeOffset = value;
    }

    @Override
    public boolean bridge$isRelativeTime() {
        return this.arclight$relativeTime;
    }

    @Override
    public void bridge$setRelativeTime(boolean value) {
        this.arclight$relativeTime = value;
    }

    @Override
    public org.bukkit.WeatherType bridge$getPlayerWeather() {
        return this.arclight$playerWeather;
    }

    @Override
    public void bridge$setPlayerWeather(org.bukkit.WeatherType value) {
        this.arclight$playerWeather = value;
    }

    @Override
    public void bridge$resetPlayerWeather() {
        this.arclight$playerWeather = null;
    }

    @Override
    public long bridge$getLoginTime() {
        return this.arclight$loginTime;
    }

    @Override
    public int bridge$getNewExp() {
        return this.arclight$newExp;
    }

    @Override
    public void bridge$setNewExp(int value) {
        this.arclight$newExp = value;
    }

    @Override
    public int bridge$getNewTotalExp() {
        return this.arclight$newTotalExp;
    }

    @Override
    public void bridge$setNewTotalExp(int value) {
        this.arclight$newTotalExp = value;
    }

    @Override
    public int bridge$getNewLevel() {
        return this.arclight$newLevel;
    }

    @Override
    public void bridge$setNewLevel(int value) {
        this.arclight$newLevel = value;
    }

    @Override
    public int bridge$getPaperExpToDrop() {
        return this.arclight$expToDrop;
    }

    @Override
    public void bridge$setPaperExpToDrop(int value) {
        this.arclight$expToDrop = value;
    }

    @Override
    public boolean bridge$getKeepLevel() {
        return this.arclight$keepLevel;
    }

    @Override
    public void bridge$setKeepLevel(boolean value) {
        this.arclight$keepLevel = value;
    }

    @Override
    public net.kyori.adventure.util.TriState bridge$getFlyingFallDamage() {
        return this.arclight$flyingFallDamage;
    }

    @Override
    public void bridge$setFlyingFallDamage(net.kyori.adventure.util.TriState value) {
        this.arclight$flyingFallDamage = value;
    }

    @Override
    public double bridge$getMaxHealthCache() {
        return this.arclight$maxHealthCache;
    }

    @Override
    public void bridge$setMaxHealthCache(double value) {
        this.arclight$maxHealthCache = value;
    }

    @Override
    public boolean bridge$queueHealthUpdatePacket() {
        return this.arclight$queueHealthUpdatePacket;
    }

    @Override
    public void bridge$setQueuedHealthUpdatePacket(
            net.minecraft.network.protocol.game.ClientboundSetHealthPacket packet) {
        this.arclight$queuedHealthUpdatePacket = packet;
    }

    @Override
    public boolean bridge$hasSentListPacket() {
        net.minecraft.server.level.ServerPlayer player =
                (net.minecraft.server.level.ServerPlayer) (Object) this;
        return player.getServer().getPlayerList().getPlayers().contains(player);
    }

    @Override
    public void bridge$setGameProfile(com.mojang.authlib.GameProfile profile) {
        ((org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerDataBridge)
                        (Object) this)
                .bridge$setGameProfile(profile);
    }

    @Override
    public byte bridge$getSkinParts() {
        net.minecraft.server.level.ServerPlayer player =
                (net.minecraft.server.level.ServerPlayer) (Object) this;
        return ((org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerDataBridge)
                        player)
                .bridge$getSkinParts();
    }

    @Override
    public org.bukkit.Location bridge$getCompassTarget() {
        return this.arclight$compassTarget;
    }

    @Override
    public void bridge$setCompassTarget(org.bukkit.Location location) {
        this.arclight$compassTarget = location;
    }

    @Override
    public boolean bridge$isClosingContainerWithReason() {
        return this.arclight$closingContainerWithReason;
    }

    @Override
    public void bridge$setClosingContainerWithReason(boolean closing) {
        this.arclight$closingContainerWithReason = closing;
    }

    @Override
    public void bridge$updatePlayerWeather() {
        net.minecraft.server.level.ServerPlayer player =
                (net.minecraft.server.level.ServerPlayer) (Object) this;
        if (player.connection == null) return;
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        org.bukkit.WeatherType weather = this.arclight$playerWeather;
        boolean raining =
                weather == null ? level.isRaining() : weather == org.bukkit.WeatherType.DOWNFALL;
        boolean thundering =
                weather == null
                        ? level.isThundering()
                        : weather == org.bukkit.WeatherType.DOWNFALL && level.isThundering();
        float rainLevel = weather == null ? level.getRainLevel(1.0F) : (raining ? 1.0F : 0.0F);
        float thunderLevel =
                weather == null ? level.getThunderLevel(1.0F) : (thundering ? 1.0F : 0.0F);
        if (!this.arclight$weatherSent || this.arclight$lastRaining != raining) {
            player.connection.send(
                    new ClientboundGameEventPacket(
                            raining
                                    ? ClientboundGameEventPacket.START_RAINING
                                    : ClientboundGameEventPacket.STOP_RAINING,
                            0.0F));
        }
        if (this.arclight$lastRainLevel != rainLevel) {
            player.connection.send(
                    new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                            net.minecraft.network.protocol.game.ClientboundGameEventPacket
                                    .RAIN_LEVEL_CHANGE,
                            rainLevel));
        }
        if (this.arclight$lastThunderLevel != thunderLevel) {
            player.connection.send(
                    new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                            net.minecraft.network.protocol.game.ClientboundGameEventPacket
                                    .THUNDER_LEVEL_CHANGE,
                            thunderLevel));
        }
        this.arclight$weatherSent = true;
        this.arclight$lastRaining = raining;
        this.arclight$lastRainLevel = rainLevel;
        this.arclight$lastThunderLevel = thunderLevel;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "tick",
            at = @org.spongepowered.asm.mixin.injection.At("TAIL"))
    private void arclight$tickPlayerWeather(
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        this.bridge$updatePlayerWeather();
    }

    @Override
    public int bridge$getClientViewDistance(int fallback) {
        return this.arclight$clientViewDistance == Integer.MIN_VALUE
                ? fallback
                : this.arclight$clientViewDistance;
    }

    @Override
    public void bridge$setClientViewDistance(int value) {
        this.arclight$clientViewDistance = value;
    }

    @Override
    public String bridge$getLocale() {
        return this.arclight$locale;
    }

    @Override
    public java.util.Locale bridge$getAdventureLocale() {
        return this.arclight$adventureLocale;
    }

    @Override
    public void bridge$setLocale(String locale, java.util.Locale adventureLocale) {
        this.arclight$locale = locale;
        this.arclight$adventureLocale = adventureLocale;
    }

    @Override
    public boolean bridge$getAffectsSpawning() {
        return this.arclight$affectsSpawning;
    }

    @Override
    public int[] bridge$getMobCounts() {
        return this.arclight$mobCounts;
    }

    @Override
    public int[] bridge$getMobBackoffCounts() {
        return this.arclight$mobBackoffCounts;
    }

    @Override
    public void bridge$setAffectsSpawning(boolean value) {
        this.arclight$affectsSpawning = value;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "updateOptions",
            at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void arclight$storePaperClientSettings(
            ServerboundClientInformationPacket packet,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        this.arclight$clientViewDistance = packet.viewDistance();
        this.arclight$locale = packet.language();
        this.arclight$adventureLocale =
                net.kyori.adventure.translation.Translator.parseLocale(packet.language());
    }

    @Override
    public void bridge$setGameModeChangeCause(
            org.bukkit.event.player.PlayerGameModeChangeEvent.Cause cause, Component message) {
        this.arclight$gameModeChangeCause = cause;
        this.arclight$gameModeChangeMessage = message;
    }

    @Override
    public boolean bridge$isHandlingGameModeChangeEvent() {
        return this.arclight$handlingGameModeChangeEvent;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "setGameMode",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            cancellable = true)
    private void arclight$callGameModeChangeEvent(
            net.minecraft.world.level.GameType gameMode,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (this.arclight$handlingGameModeChangeEvent) return;
        net.minecraft.server.level.ServerPlayer player =
                (net.minecraft.server.level.ServerPlayer) (Object) this;
        if (player.gameMode.getGameModeForPlayer() == gameMode) {
            this.arclight$gameModeChangeCause =
                    org.bukkit.event.player.PlayerGameModeChangeEvent.Cause.UNKNOWN;
            this.arclight$gameModeChangeMessage = null;
            cir.cancel();
            return;
        }
        this.arclight$handlingGameModeChangeEvent = true;
        org.bukkit.event.player.PlayerGameModeChangeEvent event =
                new org.bukkit.event.player.PlayerGameModeChangeEvent(
                        (org.bukkit.entity.Player)
                                ((org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge)
                                                player)
                                        .bridge$getBukkitEntity(),
                        org.bukkit.GameMode.getByValue(gameMode.getId()),
                        this.arclight$gameModeChangeCause,
                        this.arclight$gameModeChangeMessage);
        org.bukkit.Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            this.arclight$handlingGameModeChangeEvent = false;
            this.arclight$gameModeChangeCause =
                    org.bukkit.event.player.PlayerGameModeChangeEvent.Cause.UNKNOWN;
            this.arclight$gameModeChangeMessage = null;
            cir.cancel();
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "setGameMode",
            at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void arclight$finishGameModeChangeEvent(
            net.minecraft.world.level.GameType gameMode,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        this.arclight$handlingGameModeChangeEvent = false;
        this.arclight$gameModeChangeCause =
                org.bukkit.event.player.PlayerGameModeChangeEvent.Cause.UNKNOWN;
        this.arclight$gameModeChangeMessage = null;
    }

    @Override
    public void bridge$setHurtDirection(float direction) {
        ((org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerDataBridge) this)
                .bridge$setHurtDir(direction);
    }

    @Override
    public net.minecraft.world.entity.Entity bridge$releaseShoulderEntity(boolean left) {
        net.minecraft.world.entity.player.Player player =
                (net.minecraft.world.entity.player.Player) (Object) this;
        net.minecraft.nbt.CompoundTag data =
                left ? player.getShoulderEntityLeft() : player.getShoulderEntityRight();
        if (data.isEmpty()) return null;
        if (left) player.setShoulderEntityLeft(new net.minecraft.nbt.CompoundTag());
        else player.setShoulderEntityRight(new net.minecraft.nbt.CompoundTag());
        net.minecraft.world.entity.Entity entity =
                net.minecraft.world.entity.EntityType.create(data, player.level()).orElse(null);
        if (entity != null) {
            entity.moveTo(
                    player.getX(), player.getY() + 0.7D, player.getZ(), player.getYRot(), 0.0F);
            player.level().addFreshEntity(entity);
        }
        return entity;
    }
}
