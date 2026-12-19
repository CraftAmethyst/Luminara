package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.world.entity.monster.Ghast;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Ghast.class)
public interface GhastAccess {
    @Accessor("explosionPower")
    void bridge$setExplosionPower(int power);
}
