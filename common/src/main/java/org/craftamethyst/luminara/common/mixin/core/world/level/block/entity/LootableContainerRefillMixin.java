package org.craftamethyst.luminara.common.mixin.core.world.level.block.entity;

import com.destroystokyo.paper.loottable.PaperLootableBlockInventory;
import com.destroystokyo.paper.loottable.PaperLootableInventoryData;
import com.destroystokyo.paper.loottable.PaperTileEntityLootableInventory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

import org.craftamethyst.luminara.common.bridge.core.world.storage.loot.LootableDataBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RandomizableContainerBlockEntity.class)
public abstract class LootableContainerRefillMixin {

    @Unique private ResourceLocation arclight$lootTableBeforeFill;
    @Unique private long arclight$lootTableSeedBeforeFill;
    @Unique private Player arclight$lootPlayer;
    @Unique private boolean arclight$refillPending;

    @Inject(method = "unpackLootTable", at = @At("HEAD"), cancellable = true)
    private void arclight$checkRefill(Player player, CallbackInfo ci) {
        RandomizableContainerBlockEntity container =
                (RandomizableContainerBlockEntity) (Object) this;
        if (container.getLevel() == null || container.getLevel().getServer() == null) {
            return;
        }
        PaperLootableBlockInventory inventory = new PaperTileEntityLootableInventory(container);
        PaperLootableInventoryData data =
                ((LootableDataBridge) container).bridge$getLootableData(inventory);
        if (!data.shouldReplenish(player)) {
            ci.cancel();
            return;
        }
        this.arclight$lootTableBeforeFill = container.lootTable;
        this.arclight$lootTableSeedBeforeFill = container.lootTableSeed;
        this.arclight$lootPlayer = player;
        this.arclight$refillPending = true;
    }

    @Inject(method = "unpackLootTable", at = @At("RETURN"))
    private void arclight$recordRefill(Player player, CallbackInfo ci) {
        if (!this.arclight$refillPending) {
            return;
        }
        RandomizableContainerBlockEntity container =
                (RandomizableContainerBlockEntity) (Object) this;
        PaperLootableBlockInventory inventory = new PaperTileEntityLootableInventory(container);
        PaperLootableInventoryData data =
                ((LootableDataBridge) container).bridge$getLootableData(inventory);
        data.processRefill(this.arclight$lootPlayer);
        if (inventory.getLootableSettings().autoReplenish) {
            container.lootTable = this.arclight$lootTableBeforeFill;
            container.lootTableSeed = this.arclight$lootTableSeedBeforeFill;
        }
        this.arclight$refillPending = false;
        this.arclight$lootPlayer = null;
    }
}
