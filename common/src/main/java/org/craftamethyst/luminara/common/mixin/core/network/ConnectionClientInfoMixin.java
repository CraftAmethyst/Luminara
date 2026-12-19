package org.craftamethyst.luminara.common.mixin.core.network;

import net.minecraft.network.Connection;

import org.craftamethyst.luminara.common.bridge.core.network.ConnectionClientInfoBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.net.InetSocketAddress;

@Mixin(Connection.class)
public abstract class ConnectionClientInfoMixin implements ConnectionClientInfoBridge {
    @Unique private int arclight$clientProtocolVersion = -1;
    @Unique private InetSocketAddress arclight$virtualHost;

    @Override
    public int bridge$getClientProtocolVersion() {
        return this.arclight$clientProtocolVersion;
    }

    @Override
    public void bridge$setClientProtocolVersion(int version) {
        this.arclight$clientProtocolVersion = version;
    }

    @Override
    public InetSocketAddress bridge$getVirtualHost() {
        return this.arclight$virtualHost;
    }

    @Override
    public void bridge$setVirtualHost(InetSocketAddress virtualHost) {
        this.arclight$virtualHost = virtualHost;
    }
}
