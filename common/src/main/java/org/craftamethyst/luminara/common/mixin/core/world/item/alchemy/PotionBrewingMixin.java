package org.craftamethyst.luminara.common.mixin.core.world.item.alchemy;

import io.papermc.paper.potion.PotionMix;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionBrewing;

import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.v.inventory.CraftItemStack;
import org.craftamethyst.luminara.common.bridge.core.world.item.alchemy.PotionBrewingBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mixin(PotionBrewing.class)
public abstract class PotionBrewingMixin implements PotionBrewingBridge {
    @Unique
    private static final Map<NamespacedKey, MixRegistration> luminara$potionMixes =
            new LinkedHashMap<>();

    @Accessor("CONTAINER_MIXES")
    private static List<Object> luminara$containerMixes() {
        throw new AssertionError();
    }

    @Accessor("POTION_MIXES")
    private static List<Object> luminara$potionTypeMixes() {
        throw new AssertionError();
    }

    @Accessor("ALLOWED_CONTAINERS")
    private static List<Object> luminara$allowedContainers() {
        throw new AssertionError();
    }

    @Invoker("addContainerRecipe")
    private static void luminara$addContainerRecipe(Item input, Item ingredient, Item result) {
        throw new AssertionError();
    }

    @Override
    public Object bridge$addPotionMix(PotionMix mix) {
        NamespacedKey key = mix.getKey();
        bridge$removePotionMix(key);

        ItemStack output = CraftItemStack.asNMSCopy(mix.getResult());
        if (output.isEmpty() || !(output.getItem() instanceof PotionItem)) {
            throw new IllegalArgumentException("Potion mix result must be a potion item: " + key);
        }
        List<Object> added = new ArrayList<>();
        List<ItemStack> inputs = luminara$toNmsChoices(mix.getInput());
        List<ItemStack> ingredients = luminara$toNmsChoices(mix.getIngredient());
        List<Object> hostMixes = luminara$containerMixes();
        for (ItemStack input : inputs) {
            if (input.isEmpty() || !(input.getItem() instanceof PotionItem)) {
                throw new IllegalArgumentException(
                        "Potion mix input must be a potion item: " + key);
            }
            for (ItemStack ingredient : ingredients) {
                if (ingredient.isEmpty()) continue;
                int before = hostMixes.size();
                luminara$addContainerRecipe(
                        input.getItem(), ingredient.getItem(), output.getItem());
                added.add(hostMixes.get(before));
            }
        }
        luminara$potionMixes.put(key, new MixRegistration(mix, added));
        return added;
    }

    @Override
    public void bridge$removePotionMix(NamespacedKey key) {
        MixRegistration registration = luminara$potionMixes.remove(key);
        if (registration != null) luminara$containerMixes().removeAll(registration.mixes());
    }

    @Override
    public void bridge$resetPotionMixes() {
        luminara$potionMixes.clear();
        luminara$containerMixes().clear();
        luminara$potionTypeMixes().clear();
        luminara$allowedContainers().clear();
        PotionBrewing.bootStrap();
    }

    @Inject(method = "mix", at = @At("HEAD"), cancellable = true)
    private static void luminara$usePaperMix(
            ItemStack ingredient, ItemStack input, CallbackInfoReturnable<ItemStack> callback) {
        org.bukkit.inventory.ItemStack bukkitInput = CraftItemStack.asCraftMirror(input);
        org.bukkit.inventory.ItemStack bukkitIngredient = CraftItemStack.asCraftMirror(ingredient);
        for (MixRegistration registration : luminara$potionMixes.values()) {
            PotionMix mix = registration.mix();
            if (mix.getInput().test(bukkitInput) && mix.getIngredient().test(bukkitIngredient)) {
                callback.setReturnValue(CraftItemStack.asNMSCopy(mix.getResult()));
                return;
            }
        }
    }

    @Unique
    private static List<ItemStack> luminara$toNmsChoices(org.bukkit.inventory.RecipeChoice choice) {
        if (choice instanceof org.bukkit.inventory.RecipeChoice.MaterialChoice materialChoice) {
            return materialChoice.getChoices().stream()
                    .map(
                            material ->
                                    CraftItemStack.asNMSCopy(
                                            new org.bukkit.inventory.ItemStack(material)))
                    .toList();
        }
        if (choice instanceof org.bukkit.inventory.RecipeChoice.ExactChoice exactChoice) {
            return exactChoice.getChoices().stream().map(CraftItemStack::asNMSCopy).toList();
        }
        throw new IllegalArgumentException("Unknown recipe choice: " + choice);
    }

    @Unique
    private record MixRegistration(PotionMix mix, List<Object> mixes) {}
}
