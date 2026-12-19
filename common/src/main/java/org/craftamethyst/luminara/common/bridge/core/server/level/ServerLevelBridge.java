package org.craftamethyst.luminara.common.bridge.core.server.level;

import io.papermc.paper.configuration.WorldConfiguration;

/** Access to the live Paper configuration associated with one server world. */
public interface ServerLevelBridge {
    WorldConfiguration bridge$getPaperConfig();
}
