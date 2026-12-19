package org.craftamethyst.luminara.common.mixin.core.world.item.crafting;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import org.craftamethyst.luminara.common.bridge.core.item.crafting.RecipeManagerBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.HashMap;
import java.util.Map;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin implements RecipeManagerBridge {

    @Shadow public Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes;

    @Override
    public void bridge$addRecipe(Recipe<?> recipe) {
        this.recipes
                .computeIfAbsent(recipe.getType(), type -> new HashMap<>())
                .put(recipe.getId(), recipe);
    }

    @Override
    public void bridge$clearRecipes() {
        this.recipes.clear();
    }

    @Override
    public boolean bridge$removeRecipe(ResourceLocation key) {
        for (Map<ResourceLocation, Recipe<?>> recipesByType : this.recipes.values()) {
            if (recipesByType.remove(key) != null) {
                return true;
            }
        }
        return false;
    }
}
