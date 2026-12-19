package org.craftamethyst.luminara.common.bridge.core.item.crafting;

import net.minecraft.world.item.crafting.Recipe;

public interface RecipeManagerBridge {
    void bridge$addRecipe(Recipe<?> recipe);

    void bridge$clearRecipes();

    boolean bridge$removeRecipe(net.minecraft.resources.ResourceLocation key);
}
