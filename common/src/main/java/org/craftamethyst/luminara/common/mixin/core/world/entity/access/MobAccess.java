package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mob.class)
public interface MobAccess {
    @Invoker("getAmbientSound")
    SoundEvent bridge$getAmbientSound();
}
