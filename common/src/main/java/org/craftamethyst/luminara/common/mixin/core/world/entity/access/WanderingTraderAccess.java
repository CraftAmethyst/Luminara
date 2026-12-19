package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.npc.WanderingTrader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(WanderingTrader.class)
public interface WanderingTraderAccess {
    @Invoker("getWanderTarget")
    BlockPos bridge$getWanderTarget();
}
