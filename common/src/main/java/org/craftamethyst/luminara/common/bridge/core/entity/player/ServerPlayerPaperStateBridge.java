package org.craftamethyst.luminara.common.bridge.core.entity.player;

import net.kyori.adventure.text.Component;

public interface ServerPlayerPaperStateBridge {
    String bridge$getLegacyDisplayName();

    void bridge$setLegacyDisplayName(String name);

    Component bridge$getAdventureDisplayName();

    void bridge$setAdventureDisplayName(Component name);

    net.minecraft.network.chat.Component bridge$getPlayerListName();

    void bridge$setPlayerListName(net.minecraft.network.chat.Component name);

    int bridge$getLoadViewDistance(int fallback);

    void bridge$setLoadViewDistance(int distance);

    int bridge$getTickViewDistance(int fallback);

    void bridge$setTickViewDistance(int distance);

    int bridge$getSendViewDistance(int fallback);

    void bridge$setSendViewDistance(int distance);

    void bridge$setHurtDirection(float direction);

    net.minecraft.world.entity.Entity bridge$releaseShoulderEntity(boolean left);

    boolean bridge$hasSeenCredits();

    void bridge$setSeenCredits(boolean value);

    boolean bridge$isFauxSleeping();

    void bridge$setFauxSleeping(boolean value);

    long bridge$getTimeOffset();

    void bridge$setTimeOffset(long value);

    boolean bridge$isRelativeTime();

    void bridge$setRelativeTime(boolean value);

    org.bukkit.WeatherType bridge$getPlayerWeather();

    void bridge$setPlayerWeather(org.bukkit.WeatherType value);

    void bridge$resetPlayerWeather();

    long bridge$getLoginTime();

    int bridge$getNewExp();

    void bridge$setNewExp(int value);

    int bridge$getNewTotalExp();

    void bridge$setNewTotalExp(int value);

    int bridge$getNewLevel();

    void bridge$setNewLevel(int value);

    int bridge$getPaperExpToDrop();

    void bridge$setPaperExpToDrop(int value);

    boolean bridge$getKeepLevel();

    void bridge$setKeepLevel(boolean value);

    net.kyori.adventure.util.TriState bridge$getFlyingFallDamage();

    void bridge$setFlyingFallDamage(net.kyori.adventure.util.TriState value);

    double bridge$getMaxHealthCache();

    void bridge$setMaxHealthCache(double value);

    boolean bridge$queueHealthUpdatePacket();

    void bridge$setQueuedHealthUpdatePacket(
            net.minecraft.network.protocol.game.ClientboundSetHealthPacket packet);

    boolean bridge$hasSentListPacket();

    void bridge$setGameProfile(com.mojang.authlib.GameProfile profile);

    byte bridge$getSkinParts();

    org.bukkit.Location bridge$getCompassTarget();

    void bridge$setCompassTarget(org.bukkit.Location location);

    boolean bridge$isClosingContainerWithReason();

    void bridge$setClosingContainerWithReason(boolean closing);

    void bridge$updatePlayerWeather();

    void bridge$setGameModeChangeCause(
            org.bukkit.event.player.PlayerGameModeChangeEvent.Cause cause,
            net.kyori.adventure.text.Component message);

    boolean bridge$isHandlingGameModeChangeEvent();

    int bridge$getClientViewDistance(int fallback);

    void bridge$setClientViewDistance(int value);

    String bridge$getLocale();

    java.util.Locale bridge$getAdventureLocale();

    void bridge$setLocale(String locale, java.util.Locale adventureLocale);

    boolean bridge$getAffectsSpawning();

    void bridge$setAffectsSpawning(boolean value);

    int[] bridge$getMobCounts();

    int[] bridge$getMobBackoffCounts();
}
