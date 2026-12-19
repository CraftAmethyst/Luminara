package org.craftamethyst.luminara.common.bridge.core.network;

import java.net.InetSocketAddress;

public interface ConnectionClientInfoBridge {
    int bridge$getClientProtocolVersion();

    void bridge$setClientProtocolVersion(int version);

    InetSocketAddress bridge$getVirtualHost();

    void bridge$setVirtualHost(InetSocketAddress virtualHost);
}
