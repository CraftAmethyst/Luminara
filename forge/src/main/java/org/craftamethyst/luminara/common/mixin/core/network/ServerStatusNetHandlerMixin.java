package org.craftamethyst.luminara.common.mixin.core.network;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.mojang.authlib.GameProfile;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.status.ClientboundStatusResponsePacket;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.network.ServerStatusPacketListenerImpl;
import net.minecraftforge.server.ServerLifecycleHooks;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.util.CraftIconCache;
import org.craftamethyst.luminara.common.mod.util.ArclightPingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(ServerStatusPacketListenerImpl.class)
public class ServerStatusNetHandlerMixin {

    @Redirect(
            method = "handleStatusRequest",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void arclight$handleServerPing(Connection networkManager, Packet<?> packetIn) {
        var server = ServerLifecycleHooks.getCurrentServer();
        ArclightPingEvent event = new ArclightPingEvent(networkManager, server);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            networkManager.disconnect(null);
            return;
        }
        List<GameProfile> profiles = new ArrayList<>(event.getPlayerSample().size());
        for (PlayerProfile profile : event.getPlayerSample()) {
            profiles.add(
                    new GameProfile(
                            profile.getId() == null ? new java.util.UUID(0, 0) : profile.getId(),
                            profile.getName() == null ? "" : profile.getName()));
        }
        Optional<ServerStatus.Players> playerSample =
                event.shouldHidePlayers()
                        ? Optional.empty()
                        : Optional.of(
                                new ServerStatus.Players(
                                        event.getMaxPlayers(), event.getNumPlayers(), profiles));
        ServerStatus ping =
                new ServerStatus(
                        io.papermc.paper.adventure.PaperAdventure.asVanilla(
                                org.craftamethyst.luminara.common.adventure.PaperAdventure
                                        .legacyToAdventure(event.getMotd())),
                        playerSample,
                        Optional.of(
                                new ServerStatus.Version(
                                        event.getVersion(), event.getProtocolVersion())),
                        event.getServerIcon() != null
                                ? Optional.of(
                                        new ServerStatus.Favicon(
                                                ((CraftIconCache) event.getServerIcon()).value))
                                : Optional.empty(),
                        server.enforceSecureProfile(),
                        Optional.of(new net.minecraftforge.network.ServerStatusPing()));
        networkManager.send(new ClientboundStatusResponsePacket(ping));
    }
}
