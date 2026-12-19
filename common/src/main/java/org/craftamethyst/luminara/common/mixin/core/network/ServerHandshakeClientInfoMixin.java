package org.craftamethyst.luminara.common.mixin.core.network;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;

import org.craftamethyst.luminara.common.bridge.core.network.ConnectionClientInfoBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.InetSocketAddress;

@Mixin(ServerHandshakePacketListenerImpl.class)
public abstract class ServerHandshakeClientInfoMixin {
    @Shadow @Final private Connection connection;

    @Inject(method = "handleIntention", at = @At("HEAD"))
    private void arclight$captureClientInfo(ClientIntentionPacket packet, CallbackInfo ci) {
        ConnectionClientInfoBridge info = (ConnectionClientInfoBridge) this.connection;
        info.bridge$setClientProtocolVersion(packet.getProtocolVersion());
        String hostName = packet.hostName;
        int forwardedAddress = hostName.indexOf('\0');
        if (forwardedAddress >= 0) hostName = hostName.substring(0, forwardedAddress);
        info.bridge$setVirtualHost(InetSocketAddress.createUnresolved(hostName, packet.port));
    }
}
