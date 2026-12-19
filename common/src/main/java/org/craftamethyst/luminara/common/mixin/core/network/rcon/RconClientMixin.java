package org.craftamethyst.luminara.common.mixin.core.network.rcon;

import net.minecraft.server.ServerInterface;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.rcon.RconConsoleSource;

import org.craftamethyst.luminara.common.bridge.core.network.rcon.RConConsoleSourceBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.net.Socket;
import java.net.SocketAddress;

@Mixin(targets = "net.minecraft.server.rcon.thread.RconClient")
public abstract class RconClientMixin {

    @Shadow @Final private Socket client;

    @Redirect(
            method = "run",
            at =
                    @org.spongepowered.asm.mixin.injection.At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/ServerInterface;runCommand(Ljava/lang/String;)Ljava/lang/String;"))
    private String arclight$runCommandWithAddress(ServerInterface server, String command) {
        RconConsoleSource source = ((DedicatedServer) server).rconConsoleSource;
        RConConsoleSourceBridge bridge = (RConConsoleSourceBridge) (Object) source;
        synchronized (source) {
            SocketAddress previous = bridge.bridge$getSocketAddress();
            bridge.bridge$setSocketAddress(this.client.getRemoteSocketAddress());
            try {
                return server.runCommand(command);
            } finally {
                bridge.bridge$setSocketAddress(previous);
            }
        }
    }
}
