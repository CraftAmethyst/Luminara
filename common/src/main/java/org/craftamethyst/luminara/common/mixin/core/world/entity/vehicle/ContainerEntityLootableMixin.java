package org.craftamethyst.luminara.common.mixin.core.world.entity.vehicle;

import com.destroystokyo.paper.loottable.PaperContainerEntityLootableInventory;
import com.destroystokyo.paper.loottable.PaperLootableInventoryData;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import org.craftamethyst.luminara.common.bridge.core.world.storage.loot.LootableDataBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(ContainerEntity.class)
public interface ContainerEntityLootableMixin {

    /**
     * Applies Paper loot refill handling to the container entity's default loot method.
     *
     * @author crystalWinter666
     * @reason Mixin injectors do not support interface methods.
     */
    @Overwrite
    default void unpackChestVehicleLootTable(Player player) {
        ContainerEntity container = (ContainerEntity) this;
        Entity entity = (Entity) container;
        MinecraftServer server = container.level().getServer();
        PaperContainerEntityLootableInventory inventory =
                new PaperContainerEntityLootableInventory(container);
        PaperLootableInventoryData data =
                ((LootableDataBridge) entity).bridge$getLootableData(inventory);

        if (data.shouldReplenish(player) && server != null) {
            ResourceLocation lootTableId = container.getLootTable();
            LootTable lootTable = server.getLootData().getLootTable(lootTableId);
            if (player != null) {
                CriteriaTriggers.GENERATE_LOOT.trigger((ServerPlayer) player, lootTableId);
            }

            data.processRefill(player);
            LootParams.Builder lootParams =
                    new LootParams.Builder((ServerLevel) container.level())
                            .withParameter(LootContextParams.ORIGIN, container.position());
            if (container instanceof AbstractMinecartContainer minecart) {
                lootParams.withParameter(LootContextParams.KILLER_ENTITY, minecart);
            }
            if (player != null) {
                lootParams
                        .withLuck(player.getLuck())
                        .withParameter(LootContextParams.THIS_ENTITY, player);
            }
            lootTable.fill(
                    container,
                    lootParams.create(LootContextParamSets.CHEST),
                    container.getLootTableSeed());
        }
    }
}
