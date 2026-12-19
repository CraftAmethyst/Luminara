package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicInteger;

@Mixin(Entity.class)
public interface EntityCounterAccess {
    @Accessor("ENTITY_COUNTER")
    static AtomicInteger bridge$entityCounter() {
        throw new AssertionError();
    }
}
