package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.world.entity.monster.piglin.Piglin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Piglin.class)
public interface PiglinChargingAccess {
    @Invoker("isChargingCrossbow")
    boolean bridge$isChargingCrossbow();
}
