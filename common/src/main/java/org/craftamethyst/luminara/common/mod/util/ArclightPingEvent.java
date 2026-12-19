package org.craftamethyst.luminara.common.mod.util;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import com.destroystokyo.paper.network.StatusClient;

import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.util.CraftIconCache;
import org.bukkit.entity.Player;
import org.bukkit.util.CachedServerIcon;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.network.ConnectionClientInfoBridge;
import org.jetbrains.annotations.NotNull;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class ArclightPingEvent extends PaperServerListPingEvent {

    private final Object[] players;

    public ArclightPingEvent(Connection networkManager, MinecraftServer server) {
        super(
                new StatusClient() {
                    @Override
                    public InetSocketAddress getAddress() {
                        return (InetSocketAddress) networkManager.getRemoteAddress();
                    }

                    @Override
                    public int getProtocolVersion() {
                        return ((org.craftamethyst.luminara.common.bridge.core.network
                                                .ConnectionClientInfoBridge)
                                        networkManager)
                                .bridge$getClientProtocolVersion();
                    }

                    @Override
                    public InetSocketAddress getVirtualHost() {
                        return ((ConnectionClientInfoBridge) networkManager)
                                .bridge$getVirtualHost();
                    }
                },
                ((CraftServer) Bukkit.getServer()).motd(),
                server.getPlayerCount(),
                server.getPlayerList().getMaxPlayers(),
                server.getServerModName() + " " + server.getServerVersion(),
                ((org.craftamethyst.luminara.common.bridge.core.network.ConnectionClientInfoBridge)
                                networkManager)
                        .bridge$getClientProtocolVersion(),
                ((CraftServer) Bukkit.getServer()).getServerIcon());
        this.players = server.getPlayerList().players.toArray();
        setHidePlayers(server.hidesOnlinePlayers());
        ArrayList<com.destroystokyo.paper.profile.PlayerProfile> sample =
                new ArrayList<>(this.players.length);
        for (Object online : this.players) {
            ServerPlayer player = (ServerPlayer) online;
            if (player != null) {
                com.mojang.authlib.GameProfile profile =
                        player.allowsListing()
                                ? player.getGameProfile()
                                : MinecraftServer.ANONYMOUS_PLAYER_PROFILE;
                sample.add(Bukkit.createProfile(profile.getId(), profile.getName()));
            }
        }
        int sampleSize = sample.size();
        if (!server.hidesOnlinePlayers() && sampleSize > 0) {
            Collections.shuffle(sample);
            sampleSize = Math.min(sampleSize, org.spigotmc.SpigotConfig.playerSample);
        }
        getPlayerSample().addAll(sample.subList(0, sampleSize));
    }

    @Override
    public void setServerIcon(CachedServerIcon icon) {
        if (icon != null && !(icon instanceof CraftIconCache)) {
            throw new IllegalArgumentException(icon + " was not created by " + CraftServer.class);
        }
        super.setServerIcon(icon);
    }

    @Override
    @NotNull
    public Iterator<Player> iterator() throws UnsupportedOperationException {
        return new Iterator<>() {
            int i;
            int ret = Integer.MIN_VALUE;
            ServerPlayer player;

            @Override
            public boolean hasNext() {
                if (this.player != null) {
                    return true;
                }
                Object[] currentPlayers = players;
                for (int length = currentPlayers.length, i = this.i; i < length; ++i) {
                    ServerPlayer player = (ServerPlayer) currentPlayers[i];
                    if (player != null) {
                        this.i = i + 1;
                        this.player = player;
                        return true;
                    }
                }
                return false;
            }

            @Override
            public Player next() {
                if (!this.hasNext()) {
                    throw new NoSuchElementException();
                }
                ServerPlayer player = this.player;
                this.player = null;
                this.ret = this.i - 1;
                return ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity();
            }

            @Override
            public void remove() {
                Object[] currentPlayers = players;
                int i = this.ret;
                if (i < 0 || currentPlayers[i] == null) {
                    throw new IllegalStateException();
                }
                currentPlayers[i] = null;
            }
        };
    }
}
