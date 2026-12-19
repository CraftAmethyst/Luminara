package org.craftamethyst.luminara.common.adventure;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ComponentUtils;

import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v.command.VanillaCommandWrapper;
import org.bukkit.craftbukkit.v.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.craftamethyst.luminara.common.bridge.core.command.CommandSourceBridge;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

// Adventure integration for Luminara
public final class PaperAdventure {

    private static final LegacyComponentSerializer LEGACY_SERIALIZER =
            LegacyComponentSerializer.legacySection();
    private static final PlainTextComponentSerializer PLAIN_SERIALIZER =
            PlainTextComponentSerializer.plainText();
    private static final MiniMessage MINI_MESSAGE = createMiniMessage();

    private PaperAdventure() {
        throw new RuntimeException("PaperAdventure is not to be instantiated!");
    }

    private static MiniMessage createMiniMessage() {
        return MiniMessage.builder().build();
    }

    // Delegate component conversion to Paper's runtime implementation.
    public static net.minecraft.network.chat.Component asVanilla(@NotNull Component component) {
        return io.papermc.paper.adventure.PaperAdventure.asVanilla(component);
    }

    public static @NotNull Component asAdventure(
            @NotNull net.minecraft.network.chat.Component component) {
        return io.papermc.paper.adventure.PaperAdventure.asAdventure(component);
    }

    // Convert legacy string to Adventure Component
    public static @NotNull Component legacyToAdventure(@NotNull String legacy) {
        return LEGACY_SERIALIZER.deserialize(legacy);
    }

    // Convert Adventure Component to legacy string
    public static @NotNull String adventureToLegacy(@NotNull Component component) {
        return LEGACY_SERIALIZER.serialize(component);
    }

    // Convert Adventure Component to plain text
    public static @NotNull String asPlain(@NotNull Component component) {
        return PLAIN_SERIALIZER.serialize(component);
    }

    // Convert MiniMessage string to Adventure Component
    public static @NotNull Component miniMessageToAdventure(@NotNull String miniMessage) {
        return MINI_MESSAGE.deserialize(miniMessage);
    }

    // Convert Adventure Component to MiniMessage string
    public static @NotNull String adventureToMiniMessage(@NotNull Component component) {
        return MINI_MESSAGE.serialize(component);
    }

    // Get MiniMessage instance
    public static @NotNull MiniMessage miniMessage() {
        return MINI_MESSAGE;
    }

    // Enhanced message parsing that supports multiple formats
    public static @NotNull Component parseMessage(@NotNull String message) {
        // Try to detect the message format and parse accordingly
        if (message.contains("<") && message.contains(">")) {
            // Likely MiniMessage format
            return miniMessageToAdventure(message);
        } else if (message.contains("§") || message.contains("&")) {
            // Legacy format
            return legacyToAdventure(message);
        } else {
            // Plain text
            return Component.text(message);
        }
    }

    public static @NotNull Component resolveWithContext(
            @NotNull Component input,
            @Nullable CommandSender context,
            @Nullable Entity scoreboardSubject,
            boolean bypassPermissions)
            throws IOException {
        CommandSourceStack source =
                context == null ? null : VanillaCommandWrapper.getListener(context);
        boolean previous = false;
        if (source != null) {
            CommandSourceBridge bridge = (CommandSourceBridge) (Object) source;
            previous = bridge.bridge$getBypassSelectorPermissions();
            if (bypassPermissions) {
                bridge.bridge$setBypassSelectorPermissions(true);
            }
        }
        try {
            return asAdventure(
                    ComponentUtils.updateForEntity(
                            source,
                            asVanilla(input),
                            scoreboardSubject == null
                                    ? null
                                    : ((CraftEntity) scoreboardSubject).getHandle(),
                            0));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
            throw new IOException(exception);
        } finally {
            if (source != null && bypassPermissions) {
                ((CommandSourceBridge) (Object) source)
                        .bridge$setBypassSelectorPermissions(previous);
            }
        }
    }

    public static @NotNull List<Audience> audiences(
            @NotNull List<? extends CommandSender> senders) {
        return senders.stream()
                .filter(sender -> sender instanceof Audience)
                .map(sender -> (Audience) sender)
                .toList();
    }

    public static @NotNull SignedMessage createUnsignedMessage(@NotNull String content) {
        return SimpleSignedMessage.unsigned(content);
    }

    // Create signed SignedMessage
    public static @NotNull SignedMessage createSignedMessage(
            @NotNull String content, @NotNull UUID sender) {
        return SimpleSignedMessage.signed(content, sender);
    }
}
