package org.craftamethyst.luminara.common.mixin.core.commands;

import net.minecraft.commands.CommandSourceStack;

import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v.command.ServerCommandSender;
import org.craftamethyst.luminara.common.bridge.core.command.ICommandSourceBridge;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net/minecraft/commands/CommandSource$1")
public class CommandSource1Mixin implements ICommandSourceBridge {

    public CommandSender getBukkitSender(CommandSourceStack wrapper) {
        return new ServerCommandSender() {
            private final boolean isOp =
                    wrapper.hasPermission(wrapper.getServer().getOperatorUserPermissionLevel());

            @Override
            public boolean isOp() {
                return isOp;
            }

            @Override
            public void setOp(boolean value) {}

            @Override
            public void sendMessage(@NotNull String message) {}

            @Override
            public void sendMessage(@NotNull String[] messages) {}

            @NotNull
            @Override
            public net.kyori.adventure.text.Component name() {
                return net.kyori.adventure.text.Component.text(getName());
            }

            @Override
            public String getName() {
                return "NULL";
            }
        };
    }

    @Override
    public CommandSender bridge$getBukkitSender(CommandSourceStack wrapper) {
        return getBukkitSender(wrapper);
    }
}
