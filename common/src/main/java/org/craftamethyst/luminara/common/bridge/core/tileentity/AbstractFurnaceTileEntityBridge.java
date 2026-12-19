package org.craftamethyst.luminara.common.bridge.core.tileentity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public interface AbstractFurnaceTileEntityBridge {
    List<Recipe<?>> bridge$dropExp(ServerPlayer entity, ItemStack itemStack, int amount);

    int bridge$getBurnDuration(ItemStack stack);

    boolean bridge$isLit();

    it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<net.minecraft.resources.ResourceLocation>
            bridge$getRecipesUsed();

    net.minecraft.world.item.crafting.RecipeType<?> bridge$getRecipeType();

    double bridge$getCookSpeedMultiplier();

    void bridge$setCookSpeedMultiplier(double multiplier);
}
