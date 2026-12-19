package org.craftamethyst.luminara.common.mixin.core.server.level;

import net.minecraft.server.level.TicketType;

import org.craftamethyst.luminara.common.bridge.core.world.server.TicketTypeBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TicketType.class)
public abstract class TicketTypeMixin implements TicketTypeBridge {

    @Override
    @Accessor(value = "timeout")
    public abstract void bridge$setLifespan(long lifespan);
}
