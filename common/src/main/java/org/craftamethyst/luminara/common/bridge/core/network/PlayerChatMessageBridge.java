package org.craftamethyst.luminara.common.bridge.core.network;

import io.papermc.paper.adventure.ChatDecorationProcessor;

public interface PlayerChatMessageBridge {
    ChatDecorationProcessor.Result bridge$getPaperDecorationResult();

    void bridge$setPaperDecorationResult(ChatDecorationProcessor.Result result);

    net.kyori.adventure.chat.SignedMessage bridge$asAdventureSignedMessage();
}
