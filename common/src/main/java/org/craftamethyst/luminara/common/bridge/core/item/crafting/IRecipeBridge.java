package org.craftamethyst.luminara.common.bridge.core.item.crafting;

import org.bukkit.inventory.Recipe;

public interface IRecipeBridge {
    Recipe bridge$toBukkitRecipe();

    void bridge$setCopyNbt(boolean copyNbt);
}
