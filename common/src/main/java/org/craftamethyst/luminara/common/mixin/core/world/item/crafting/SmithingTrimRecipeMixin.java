package org.craftamethyst.luminara.common.mixin.core.world.item.crafting;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;

import org.bukkit.craftbukkit.v.inventory.CraftRecipe;
import org.bukkit.craftbukkit.v.inventory.CraftSmithingTrimRecipe;
import org.bukkit.craftbukkit.v.util.CraftNamespacedKey;
import org.bukkit.inventory.Recipe;
import org.craftamethyst.luminara.common.bridge.core.item.crafting.IRecipeBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SmithingTrimRecipe.class)
public class SmithingTrimRecipeMixin implements IRecipeBridge {
    private boolean luminara$copyNbt;

    @Shadow @Final Ingredient template;

    @Shadow @Final Ingredient base;

    @Shadow @Final Ingredient addition;

    // @formatter:off
    @Shadow @Final private ResourceLocation id;

    // @formatter:on

    @Override
    public Recipe bridge$toBukkitRecipe() {
        return new CraftSmithingTrimRecipe(
                CraftNamespacedKey.fromMinecraft(this.id),
                CraftRecipe.toBukkit(this.template),
                CraftRecipe.toBukkit(this.base),
                CraftRecipe.toBukkit(this.addition));
    }

    @Override
    public void bridge$setCopyNbt(boolean copyNbt) {
        this.luminara$copyNbt = copyNbt;
    }

    @Inject(
            method = "assemble",
            at = @org.spongepowered.asm.mixin.injection.At("RETURN"),
            cancellable = true)
    private void luminara$assemble(
            Container input,
            net.minecraft.core.RegistryAccess registryAccess,
            CallbackInfoReturnable<ItemStack> cir) {
        if (!this.luminara$copyNbt) {
            cir.getReturnValue().setTag(null);
        }
    }
}
