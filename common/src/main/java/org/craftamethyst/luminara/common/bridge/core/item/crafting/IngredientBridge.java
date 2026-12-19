package org.craftamethyst.luminara.common.bridge.core.item.crafting;

import net.minecraft.world.item.crafting.Ingredient;

public interface IngredientBridge {

    void bridge$setExact(boolean exact);

    boolean bridge$isExact();

    static void bridge$setExact(Ingredient ingredient, boolean exact) {
        ((IngredientBridge) (Object) ingredient).bridge$setExact(exact);
    }

    static boolean bridge$isExact(Ingredient ingredient) {
        return ((IngredientBridge) (Object) ingredient).bridge$isExact();
    }
}
