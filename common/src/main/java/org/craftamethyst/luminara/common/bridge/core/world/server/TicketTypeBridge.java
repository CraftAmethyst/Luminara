package org.craftamethyst.luminara.common.bridge.core.world.server;

import net.minecraft.server.level.TicketType;
import net.minecraft.util.Unit;

import org.bukkit.plugin.Plugin;

import java.util.Comparator;

public interface TicketTypeBridge {
    TicketType<Unit> PLUGIN = TicketType.create("plugin", (a, b) -> 0);
    TicketType<Plugin> PLUGIN_TICKET =
            TicketType.create("plugin_ticket", Comparator.comparing(it -> it.getClass().getName()));

    void bridge$setLifespan(long lifespan);
}
