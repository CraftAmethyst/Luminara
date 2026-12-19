package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractVillager.class)
public interface VillagerOffersAccess {
    @Accessor("offers")
    void bridge$setOffers(MerchantOffers offers);

    @Invoker("updateTrades")
    void bridge$updateTrades();
}
