package org.craftamethyst.luminara.common.bridge.core.network.rcon;

import java.net.SocketAddress;

public interface RConConsoleSourceBridge {
    SocketAddress bridge$getSocketAddress();

    void bridge$setSocketAddress(SocketAddress socketAddress);

    void bridge$sendMessage(String message);
}
