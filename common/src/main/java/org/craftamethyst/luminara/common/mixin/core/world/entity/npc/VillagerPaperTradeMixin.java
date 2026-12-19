package org.craftamethyst.luminara.common.mixin.core.world.entity.npc;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.npc.VillagerBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Villager.class)
public abstract class VillagerPaperTradeMixin extends AbstractVillager implements VillagerBridge {
    protected VillagerPaperTradeMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract VillagerData getVillagerData();

    @Override
    public boolean bridge$updateTrades(int amount) {
        VillagerData data = this.getVillagerData();
        Int2ObjectMap<VillagerTrades.ItemListing[]> trades =
                VillagerTrades.TRADES.get(data.getProfession());
        if (trades == null) {
            return false;
        }
        VillagerTrades.ItemListing[] listings = trades.get(data.getLevel());
        if (listings == null) {
            return false;
        }
        this.addOffersFromItemListings(this.getOffers(), listings, amount);
        return true;
    }
}
