package org.craftamethyst.luminara.common.bridge.core.server.management;

import net.kyori.adventure.audience.Audience;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import org.bukkit.Bukkit;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;

import java.util.function.Function;

public interface PlayerListPaperBridge {
    default void bridge$broadcastChatMessage(
            PlayerChatMessage message,
            ServerPlayer sender,
            ChatType.Bound chatType,
            Function<Audience, net.minecraft.network.chat.Component> unsignedFunction) {
        PlayerList playerList = (PlayerList) (Object) this;
        for (ServerPlayer viewer : playerList.getPlayers()) {
            PlayerChatMessage outgoing = message;
            if (unsignedFunction != null) {
                Audience audience = (Audience) ((EntityBridge) viewer).bridge$getBukkitEntity();
                outgoing = message.withUnsignedContent(unsignedFunction.apply(audience));
            }
            viewer.sendChatMessage(
                    OutgoingChatMessage.create(outgoing),
                    sender.shouldFilterMessageTo(viewer),
                    chatType);
        }
        PlayerChatMessage consoleMessage =
                unsignedFunction == null
                        ? message
                        : message.withUnsignedContent(
                                unsignedFunction.apply(Bukkit.getConsoleSender()));
        playerList
                .getServer()
                .logChatMessage(
                        consoleMessage.decoratedContent(),
                        chatType,
                        ((PlayerListPaperBridge) this)
                                        .bridge$verifyChatTrusted(consoleMessage, sender)
                                ? null
                                : "Not Secure");
    }

    default boolean bridge$verifyChatTrusted(PlayerChatMessage message, ServerPlayer sender) {
        net.minecraft.network.chat.RemoteChatSession session = sender.getChatSession();
        return message.hasSignatureFrom(sender.getUUID())
                && !message.hasExpiredServer(java.time.Instant.now())
                && session != null
                && message.verify(session.profilePublicKey().createSignatureValidator());
    }

    void bridge$sendPlayerPermissionLevel(
            ServerPlayer player, int permissionLevel, boolean recalculatePermissions);

    void bridge$respawn(
            ServerPlayer player,
            boolean conqueredEnd,
            org.bukkit.event.player.PlayerRespawnEvent.RespawnReason reason);
}
