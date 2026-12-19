package org.craftamethyst.luminara.common.mixin.core.world.entity;

import com.destroystokyo.paper.loottable.PaperLootableInventory;
import com.destroystokyo.paper.loottable.PaperLootableInventoryData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import org.craftamethyst.luminara.common.bridge.core.world.storage.loot.LootableDataBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PaperLootableEntityMixin implements LootableDataBridge {

    @Unique private PaperLootableInventoryData arclight$lootableData;
    @Unique private CompoundTag arclight$pendingLootableData;

    @Inject(method = "load", at = @At("RETURN"))
    private void arclight$loadLootableData(CompoundTag compound, CallbackInfo ci) {
        this.arclight$pendingLootableData = compound.copy();
        if (this.arclight$lootableData != null) {
            this.arclight$lootableData.loadNbt(compound);
        }
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void arclight$saveLootableData(
            CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.arclight$lootableData != null) {
            this.arclight$lootableData.saveNbt(compound);
        } else if (this.arclight$pendingLootableData != null
                && this.arclight$pendingLootableData.contains("Paper.LootableData")) {
            compound.put(
                    "Paper.LootableData",
                    this.arclight$pendingLootableData.get("Paper.LootableData").copy());
        }
    }

    @Override
    public PaperLootableInventoryData bridge$getLootableData(PaperLootableInventory owner) {
        if (this.arclight$lootableData == null) {
            this.arclight$lootableData = new PaperLootableInventoryData(owner);
            if (this.arclight$pendingLootableData != null) {
                this.arclight$lootableData.loadNbt(this.arclight$pendingLootableData);
                this.arclight$pendingLootableData = null;
            }
        }
        return this.arclight$lootableData;
    }
}
