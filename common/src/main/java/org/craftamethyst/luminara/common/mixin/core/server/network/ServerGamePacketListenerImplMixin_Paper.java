package org.craftamethyst.luminara.common.mixin.core.server.network;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import io.papermc.paper.adventure.ChatDecorationProcessor;
import io.papermc.paper.adventure.ChatProcessor;
import io.papermc.paper.adventure.PaperAdventure;

import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ChatDecorator;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.SocketAddress;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin_Paper
        implements org.craftamethyst.luminara.common.bridge.core.network.play
                .ServerPlayNetHandlerBridge {

    @Shadow public ServerPlayer player;

    @Shadow @Final private MinecraftServer server;

    @Shadow @Final private Connection connection;
    @Unique private String arclight$clientBrandName;

    @Override
    public SocketAddress bridge$getRemoteAddress() {
        return this.connection.getRemoteAddress();
    }

    @Override
    public String bridge$getClientBrandName() {
        return this.arclight$clientBrandName;
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"))
    private void arclight$captureClientBrand(
            ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (ServerboundCustomPayloadPacket.BRAND.equals(packet.getIdentifier())) {
            FriendlyByteBuf payload = new FriendlyByteBuf(packet.getData().copy());
            try {
                this.arclight$clientBrandName = payload.readUtf(32767);
            } finally {
                payload.release();
            }
        }
    }

    @Invoker("isChatMessageIllegal")
    protected static boolean arclight$invokeIsChatMessageIllegal(String message) {
        throw new AssertionError();
    }

    @Override
    public boolean bridge$isChatMessageIllegal(String message) {
        return arclight$invokeIsChatMessageIllegal(message);
    }

    // 1.20.1 exposes the chat helper as method_44900 on Fabric and m_244887_ on Forge.
    @Redirect(
            method = {
                "method_44900(Lnet/minecraft/network/protocol/game/ServerboundChatPacket;Ljava/util/Optional;)V",
                "m_244887_(Lnet/minecraft/network/protocol/game/ServerboundChatPacket;Ljava/util/Optional;)V"
            },
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/chat/ChatDecorator;decorate(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/Component;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Component> arclight$decoratePaperChat(
            ChatDecorator decorator, ServerPlayer sender, Component message) {
        return decorator
                .decorate(sender, message)
                .thenCompose(
                        decorated ->
                                new ChatDecorationProcessor(this.server, sender, null, decorated)
                                        .process()
                                        .thenApply(
                                                org.craftamethyst.luminara.common.mod.server
                                                                .PaperChatDecorationResultRegistry
                                                        ::registerAndGetComponent));
    }

    @Inject(method = "broadcastChatMessage", at = @At("HEAD"), cancellable = true)
    private void arclight$processPaperChat(PlayerChatMessage message, CallbackInfo ci) {
        new ChatProcessor(this.server, this.player, message, !this.server.isSameThread()).process();
        ci.cancel();
    }

    @Inject(method = "handleCustomCommandSuggestions", at = @At("HEAD"), cancellable = true)
    private void arclight$processAsyncTabComplete(
            ServerboundCommandSuggestionPacket packet, CallbackInfo ci) {
        ci.cancel();
        if (!this.server.isRunning() || this.server.isStopped() || !this.connection.isConnected()) {
            return;
        }
        try {
            ArclightServer.getChatExecutor().execute(() -> this.callAsyncTabComplete(packet));
        } catch (RejectedExecutionException ignored) {
            // The server may begin shutting down between the lifecycle check and submission.
        }
    }

    private void callAsyncTabComplete(ServerboundCommandSuggestionPacket packet) {
        if (!this.server.isRunning() || this.server.isStopped() || !this.connection.isConnected()) {
            return;
        }
        String command = packet.getCommand();
        AsyncTabCompleteEvent event =
                new AsyncTabCompleteEvent(
                        ((ServerPlayerEntityBridge) this.player).bridge$getBukkitEntity(),
                        command,
                        true,
                        null);
        event.callEvent();

        if (event.isCancelled()) {
            return;
        }
        if (!this.server.isRunning() || this.server.isStopped() || !this.connection.isConnected()) {
            return;
        }

        if (!event.isHandled()) {
            ArclightServer.getMainThreadExecutor()
                    .execute(() -> this.sendServerSuggestions(packet));
            return;
        }

        SuggestionsBuilder builder =
                new SuggestionsBuilder(command, command.length())
                        .createOffset(command.lastIndexOf(' ') + 1);
        for (AsyncTabCompleteEvent.Completion completion : event.completions()) {
            builder.suggest(
                    completion.suggestion(), PaperAdventure.asVanilla(completion.tooltip()));
        }
        Suggestions suggestions = builder.buildFuture().join();
        this.connection.send(new ClientboundCommandSuggestionsPacket(packet.getId(), suggestions));
    }

    private void sendServerSuggestions(ServerboundCommandSuggestionPacket packet) {
        if (!this.server.isRunning() || this.server.isStopped() || !this.connection.isConnected()) {
            return;
        }
        StringReader reader = new StringReader(packet.getCommand());
        if (reader.canRead() && reader.peek() == '/') {
            reader.skip();
        }
        ParseResults<net.minecraft.commands.CommandSourceStack> parseResults =
                this.server
                        .getCommands()
                        .getDispatcher()
                        .parse(reader, this.player.createCommandSourceStack());
        this.server
                .getCommands()
                .getDispatcher()
                .getCompletionSuggestions(parseResults)
                .thenAccept(
                        suggestions ->
                                this.connection.send(
                                        new ClientboundCommandSuggestionsPacket(
                                                packet.getId(), suggestions)));
    }
}
