package org.craftamethyst.luminara.common.mixin.core.world.item.crafting;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

import org.bukkit.craftbukkit.v.inventory.CraftItemStack;
import org.bukkit.craftbukkit.v.inventory.CraftRecipe;
import org.bukkit.craftbukkit.v.inventory.CraftStonecuttingRecipe;
import org.bukkit.craftbukkit.v.util.CraftNamespacedKey;
import org.bukkit.inventory.Recipe;
import org.craftamethyst.luminara.common.bridge.core.item.crafting.IRecipeBridge;
import org.craftamethyst.luminara.common.mod.util.ArclightSpecialRecipe;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StonecutterRecipe.class)
public abstract class StonecuttingRecipeMixin extends SingleItemRecipe implements IRecipeBridge {

    public StonecuttingRecipeMixin(
            RecipeType<?> type,
            RecipeSerializer<?> serializer,
            ResourceLocation id,
            String group,
            Ingredient ingredient,
            ItemStack result) {
        super(type, serializer, id, group, ingredient, result);
    }

    @Override
    public Recipe bridge$toBukkitRecipe() {
        if (this.result.isEmpty()) {
            return new ArclightSpecialRecipe(this);
        }
        CraftItemStack result = CraftItemStack.asCraftMirror(this.result);
        CraftStonecuttingRecipe recipe =
                new CraftStonecuttingRecipe(
                        CraftNamespacedKey.fromMinecraft(this.getId()),
                        result,
                        CraftRecipe.toBukkit(this.ingredient));
        recipe.setGroup(this.group == null ? "" : this.group);
        return recipe;
    }
}
