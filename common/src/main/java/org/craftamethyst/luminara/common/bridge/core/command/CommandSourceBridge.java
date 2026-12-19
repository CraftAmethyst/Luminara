package org.craftamethyst.luminara.common.bridge.core.command;

import com.mojang.brigadier.tree.CommandNode;

import net.minecraft.commands.CommandSource;

import org.bukkit.command.CommandSender;

public interface CommandSourceBridge {
    void bridge$setSource(CommandSource source);

    CommandNode<?> bridge$getCurrentCommand();

    void bridge$setCurrentCommand(CommandNode<?> node);

    boolean bridge$hasPermission(int i, String bukkitPermission);

    boolean bridge$getBypassSelectorPermissions();

    void bridge$setBypassSelectorPermissions(boolean bypassSelectorPermissions);

    CommandSender bridge$getBukkitSender();
}
