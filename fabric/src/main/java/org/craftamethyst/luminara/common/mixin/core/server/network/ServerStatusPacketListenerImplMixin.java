package org.craftamethyst.luminara.common.mixin.core.server.network;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.mojang.authlib.GameProfile;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.status.ClientboundStatusResponsePacket;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerStatusPacketListenerImpl;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.util.CraftIconCache;
import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.craftamethyst.luminara.common.mod.util.ArclightPingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(ServerStatusPacketListenerImpl.class)
public class ServerStatusPacketListenerImplMixin {
    @Redirect(
            method = "handleStatusRequest",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void luminara$handleServerPing(Connection connection, Packet<?> packet) {
        MinecraftServer server = ArclightServer.getMinecraftServer();
        ArclightPingEvent event = new ArclightPingEvent(connection, server);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            connection.disconnect(null);
            return;
        }

        List<GameProfile> sample = new ArrayList<>(event.getPlayerSample().size());
        for (PlayerProfile profile : event.getPlayerSample()) {
            sample.add(
                    new GameProfile(
                            profile.getId() == null ? new java.util.UUID(0, 0) : profile.getId(),
                            profile.getName() == null ? "" : profile.getName()));
        }
        Optional<ServerStatus.Players> players =
                event.shouldHidePlayers()
                        ? Optional.empty()
                        : Optional.of(
                                new ServerStatus.Players(
                                        event.getMaxPlayers(), event.getNumPlayers(), sample));
        Optional<ServerStatus.Favicon> favicon =
                event.getServerIcon() == null
                        ? Optional.empty()
                        : Optional.of(
                                new ServerStatus.Favicon(
                                        ((CraftIconCache) event.getServerIcon()).value));
        ServerStatus status =
                new ServerStatus(
                        io.papermc.paper.adventure.PaperAdventure.asVanilla(
                                org.craftamethyst.luminara.common.adventure.PaperAdventure
                                        .legacyToAdventure(event.getMotd())),
                        players,
                        Optional.of(
                                new ServerStatus.Version(
                                        event.getVersion(), event.getProtocolVersion())),
                        favicon,
                        server.enforceSecureProfile());
        connection.send(new ClientboundStatusResponsePacket(status));
    }
}
