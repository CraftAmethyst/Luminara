package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.projectile.ThrownTrident;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ThrownTrident.class)
public interface TridentDataAccess {
    @Accessor("ID_FOIL")
    static EntityDataAccessor<Boolean> bridge$foilData() {
        throw new AssertionError();
    }

    @Accessor("ID_LOYALTY")
    static EntityDataAccessor<Byte> bridge$loyaltyData() {
        throw new AssertionError();
    }
}
