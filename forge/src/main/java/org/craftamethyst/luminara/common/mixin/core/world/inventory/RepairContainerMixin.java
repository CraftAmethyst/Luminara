package org.craftamethyst.luminara.common.mixin.core.world.inventory;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.craftbukkit.v.inventory.CraftInventory;
import org.bukkit.craftbukkit.v.inventory.CraftInventoryAnvil;
import org.bukkit.craftbukkit.v.inventory.CraftInventoryView;
import org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.inventory.container.AnvilMenuBridge;
import org.craftamethyst.luminara.common.bridge.core.util.IWorldPosCallableBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class RepairContainerMixin extends ItemCombinerMixin implements AnvilMenuBridge {

    // @formatter:off
    @Shadow @Final public DataSlot cost;

    @Shadow public int repairItemCountCost;

    @Shadow public String itemName;

    public int cancelThisBySettingCostToMaximum = 40;
    // @formatter:on
    public int maximumRenameCostThreshold = 40;
    public int maximumAllowedRenameCost = 39;
    public int maximumRepairCost = 40;

    @Override
    public int bridge$getMaximumRepairCost() {
        return this.maximumRepairCost;
    }

    @Override
    public void bridge$setMaximumRepairCost(int maximumRepairCost) {
        this.maximumRepairCost = maximumRepairCost;
    }

    private CraftInventoryView bukkitEntity;

    @Shadow
    public static int calculateIncreasedRepairCost(int oldRepairCost) {
        return 0;
    }

    // Below overwrite is removed to support injecting into createResult()
    // See #1636
    /*
     * @author IzzelAliz
     * @reason
     */
    // @Overwrite
    // public void createResult()

    @Redirect(
            method = "createResult",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/inventory/ResultContainer;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private void arclight$callInventoryEvent(
            ResultContainer instance, int slot, ItemStack itemStack) {
        // The slot id is useless for DataSlot
        CraftEventFactory.callPrepareAnvilEvent(getBukkitView(), itemStack);
    }

    @Inject(
            method = "createResult",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/inventory/AnvilMenu;broadcastChanges()V"))
    private void arclight$sendData(CallbackInfo ci) {
        sendAllDataToRemote();
    }

    @Override
    public CraftInventoryView getBukkitView() {
        if (bukkitEntity != null) {
            return bukkitEntity;
        }

        CraftInventory inventory =
                new CraftInventoryAnvil(
                        ((IWorldPosCallableBridge) this.access).bridge$getLocation(),
                        this.inputSlots,
                        this.resultSlots,
                        (AnvilMenu) (Object) this);
        bukkitEntity =
                new CraftInventoryView(
                        ((PlayerEntityBridge) this.player).bridge$getBukkitEntity(),
                        inventory,
                        (AbstractContainerMenu) (Object) this);
        return bukkitEntity;
    }
}
