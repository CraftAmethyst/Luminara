package org.craftamethyst.luminara.common.bridge.core.entity.player;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public interface PaperServerPlayerBridge {
    int bridge$nextContainerId();

    void bridge$sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack);

    void bridge$closeContainer(org.bukkit.event.inventory.InventoryCloseEvent.Reason reason);
}
