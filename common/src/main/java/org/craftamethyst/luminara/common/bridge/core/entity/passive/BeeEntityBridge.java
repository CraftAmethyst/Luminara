package org.craftamethyst.luminara.common.bridge.core.entity.passive;

import net.kyori.adventure.util.TriState;

public interface BeeEntityBridge {
    TriState bridge$getRollingOverride();

    void bridge$setRollingOverride(TriState rolling);
}
