package org.craftamethyst.luminara.common.mixin.core.network.rcon;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.rcon.RconConsoleSource;

import org.bukkit.command.CommandSender;
import org.craftamethyst.luminara.common.bridge.core.command.ICommandSourceBridge;
import org.craftamethyst.luminara.common.bridge.core.network.rcon.RConConsoleSourceBridge;
import org.craftamethyst.luminara.common.bridge.core.server.MinecraftServerBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.net.SocketAddress;

@Mixin(RconConsoleSource.class)
public class RConConsoleSourceMixin implements ICommandSourceBridge, RConConsoleSourceBridge {

    @Unique private SocketAddress arclight$socketAddress;
    @Shadow @Final private StringBuffer buffer;

    @Shadow @Final private MinecraftServer server;

    // @formatter:on

    public CommandSender getBukkitSender() {
        return ((MinecraftServerBridge) this.server).bridge$getRemoteConsole();
    }

    public void sendMessage(String message) {
        this.buffer.append(message);
    }

    @Override
    public CommandSender bridge$getBukkitSender(CommandSourceStack wrapper) {
        return getBukkitSender();
    }

    @Override
    public void bridge$sendMessage(String message) {
        sendMessage(message);
    }

    @Override
    public SocketAddress bridge$getSocketAddress() {
        return this.arclight$socketAddress;
    }

    @Override
    public void bridge$setSocketAddress(SocketAddress socketAddress) {
        this.arclight$socketAddress = socketAddress;
    }
}
