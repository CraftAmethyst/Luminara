package org.craftamethyst.luminara.common.mixin.core.commands.arguments;

import io.papermc.paper.adventure.ChatDecorationProcessor;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.ChatDecorator;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.craftamethyst.luminara.common.mod.server.PaperChatDecorationResultRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Mixin(MessageArgument.class)
public abstract class MessageArgumentMixin {
    @Unique
    private static final ThreadLocal<Deque<WeakReference<CommandSourceStack>>>
            ARCLIGHT$COMMAND_SOURCES = ThreadLocal.withInitial(ArrayDeque::new);

    @Inject(method = "resolveSignedMessage", at = @At("HEAD"))
    private static void arclight$pushSignedCommandSource(
            Consumer<PlayerChatMessage> callback,
            CommandSourceStack source,
            PlayerChatMessage message,
            CallbackInfo ci) {
        ARCLIGHT$COMMAND_SOURCES.get().push(new WeakReference<>(source));
    }

    @Inject(method = "resolveSignedMessage", at = @At("RETURN"))
    private static void arclight$popSignedCommandSource(
            Consumer<PlayerChatMessage> callback,
            CommandSourceStack source,
            PlayerChatMessage message,
            CallbackInfo ci) {
        arclight$popCommandSource();
    }

    @Inject(method = "resolveDisguisedMessage", at = @At("HEAD"))
    private static void arclight$pushDisguisedCommandSource(
            Consumer<PlayerChatMessage> callback,
            CommandSourceStack source,
            PlayerChatMessage message,
            CallbackInfo ci) {
        ARCLIGHT$COMMAND_SOURCES.get().push(new WeakReference<>(source));
    }

    @Inject(method = "resolveDisguisedMessage", at = @At("RETURN"))
    private static void arclight$popDisguisedCommandSource(
            Consumer<PlayerChatMessage> callback,
            CommandSourceStack source,
            PlayerChatMessage message,
            CallbackInfo ci) {
        arclight$popCommandSource();
    }

    @Redirect(
            method = "resolveSignedMessage",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/chat/ChatDecorator;decorate(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/Component;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<Component> arclight$decorateSignedCommand(
            ChatDecorator decorator, ServerPlayer sender, Component message) {
        return arclight$decorateCommand(decorator, sender, message);
    }

    @Redirect(
            method = "resolveDisguisedMessage",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/chat/ChatDecorator;decorate(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/Component;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<Component> arclight$decorateDisguisedCommand(
            ChatDecorator decorator, ServerPlayer sender, Component message) {
        return arclight$decorateCommand(decorator, sender, message);
    }

    @Unique
    private static CompletableFuture<Component> arclight$decorateCommand(
            ChatDecorator decorator, ServerPlayer sender, Component message) {
        CommandSourceStack source = ARCLIGHT$COMMAND_SOURCES.get().peek().get();
        return decorator
                .decorate(sender, message)
                .thenCompose(
                        decorated ->
                                new ChatDecorationProcessor(
                                                ArclightServer.getMinecraftServer(),
                                                sender,
                                                source,
                                                decorated)
                                        .process())
                .thenApply(PaperChatDecorationResultRegistry::registerAndGetComponent);
    }

    @Unique
    private static void arclight$popCommandSource() {
        Deque<WeakReference<CommandSourceStack>> sources = ARCLIGHT$COMMAND_SOURCES.get();
        sources.pop();
        if (sources.isEmpty()) ARCLIGHT$COMMAND_SOURCES.remove();
    }
}
