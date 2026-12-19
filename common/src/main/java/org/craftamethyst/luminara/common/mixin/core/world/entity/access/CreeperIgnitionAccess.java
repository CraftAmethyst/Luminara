package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Creeper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Creeper.class)
public interface CreeperIgnitionAccess {
    @Accessor("DATA_IS_IGNITED")
    static EntityDataAccessor<Boolean> bridge$ignitedData() {
        throw new AssertionError();
    }
}
