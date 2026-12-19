package org.craftamethyst.luminara.common.mod.server;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Minimal menu owner for the temporary crafting inventory used by CraftServer. */
public final class PaperCraftingMenu extends AbstractContainerMenu {
    public PaperCraftingMenu() {
        super(null, -1);
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
