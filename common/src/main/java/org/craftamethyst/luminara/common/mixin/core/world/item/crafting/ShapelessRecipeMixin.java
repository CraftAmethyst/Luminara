package org.craftamethyst.luminara.common.mixin.core.world.item.crafting;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import org.bukkit.craftbukkit.v.inventory.CraftItemStack;
import org.bukkit.craftbukkit.v.inventory.CraftRecipe;
import org.bukkit.craftbukkit.v.inventory.CraftShapelessRecipe;
import org.bukkit.inventory.Recipe;
import org.craftamethyst.luminara.common.bridge.core.item.crafting.IRecipeBridge;
import org.craftamethyst.luminara.common.mod.util.ArclightSpecialRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ShapelessRecipe.class)
public abstract class ShapelessRecipeMixin implements IRecipeBridge {

    // @formatter:off
    @Shadow @Final ItemStack result;

    @Shadow @Final String group;

    @Shadow @Final NonNullList<Ingredient> ingredients;

    @Shadow
    public abstract CraftingBookCategory category();

    // @formatter:on

    @Override
    public Recipe bridge$toBukkitRecipe() {
        if (this.result.isEmpty()) {
            return new ArclightSpecialRecipe((ShapelessRecipe) (Object) this);
        }
        CraftItemStack result = CraftItemStack.asCraftMirror(this.result);
        CraftShapelessRecipe recipe =
                new CraftShapelessRecipe(result, (ShapelessRecipe) (Object) this);
        recipe.setGroup(this.group == null ? "" : this.group);
        recipe.setCategory(CraftRecipe.getCategory(this.category()));
        for (Ingredient list : this.ingredients) {
            recipe.addIngredient(CraftRecipe.toBukkit(list));
        }
        return recipe;
    }
}
