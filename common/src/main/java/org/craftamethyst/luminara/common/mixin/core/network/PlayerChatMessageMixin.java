package org.craftamethyst.luminara.common.mixin.core.network;

import io.papermc.paper.adventure.ChatDecorationProcessor;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FilterMask;
import net.minecraft.network.chat.PlayerChatMessage;

import org.craftamethyst.luminara.common.bridge.core.network.PlayerChatMessageBridge;
import org.craftamethyst.luminara.common.mod.server.PaperChatDecorationResultRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerChatMessage.class)
public abstract class PlayerChatMessageMixin implements PlayerChatMessageBridge {
    @Unique private ChatDecorationProcessor.Result arclight$paperDecorationResult;

    @Override
    public ChatDecorationProcessor.Result bridge$getPaperDecorationResult() {
        return this.arclight$paperDecorationResult;
    }

    @Override
    public void bridge$setPaperDecorationResult(ChatDecorationProcessor.Result result) {
        this.arclight$paperDecorationResult = result;
    }

    @Override
    public net.kyori.adventure.chat.SignedMessage bridge$asAdventureSignedMessage() {
        PlayerChatMessage message = (PlayerChatMessage) (Object) this;
        return new net.kyori.adventure.chat.SignedMessage() {
            @Override
            public java.time.Instant timestamp() {
                return message.signedBody().timeStamp();
            }

            @Override
            public long salt() {
                return message.signedBody().salt();
            }

            @Override
            public Signature signature() {
                return message.signature() == null ? null : () -> message.signature().bytes();
            }

            @Override
            public net.kyori.adventure.text.Component unsignedContent() {
                return message.unsignedContent() == null
                        ? null
                        : io.papermc.paper.adventure.PaperAdventure.asAdventure(
                                message.unsignedContent());
            }

            @Override
            public String message() {
                return message.signedContent();
            }

            @Override
            public net.kyori.adventure.identity.Identity identity() {
                return net.kyori.adventure.identity.Identity.identity(message.link().sender());
            }
        };
    }

    @Inject(method = "withUnsignedContent", at = @At("RETURN"))
    private void arclight$copyPaperDecorationResult(
            Component unsignedContent, CallbackInfoReturnable<PlayerChatMessage> cir) {
        ChatDecorationProcessor.Result result =
                PaperChatDecorationResultRegistry.take(unsignedContent);
        if (result == null) result = this.arclight$paperDecorationResult;
        if (result != null) {
            ((PlayerChatMessageBridge) (Object) cir.getReturnValue())
                    .bridge$setPaperDecorationResult(result);
        }
    }

    @Inject(
            method =
                    "filter(Lnet/minecraft/network/chat/FilterMask;)Lnet/minecraft/network/chat/PlayerChatMessage;",
            at = @At("RETURN"))
    private void arclight$preservePaperDecorationResult(
            FilterMask filterMask, CallbackInfoReturnable<PlayerChatMessage> cir) {
        if (this.arclight$paperDecorationResult != null) {
            ((PlayerChatMessageBridge) (Object) cir.getReturnValue())
                    .bridge$setPaperDecorationResult(this.arclight$paperDecorationResult);
        }
    }
}
