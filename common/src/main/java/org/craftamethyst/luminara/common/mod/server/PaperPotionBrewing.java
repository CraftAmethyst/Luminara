package org.craftamethyst.luminara.common.mod.server;

import io.papermc.paper.potion.PotionMix;

import net.minecraft.world.item.alchemy.PotionBrewing;

import org.bukkit.NamespacedKey;
import org.craftamethyst.luminara.common.bridge.core.world.item.alchemy.PotionBrewingBridge;

/** Connects Paper potion-mix operations to Minecraft's live brewing mixes. */
public final class PaperPotionBrewing {
    private PaperPotionBrewing() {}

    public static void addPotionMix(PotionMix mix) {
        bridge().bridge$addPotionMix(mix);
    }

    public static void removePotionMix(NamespacedKey key) {
        bridge().bridge$removePotionMix(key);
    }

    public static void resetPotionMixes() {
        bridge().bridge$resetPotionMixes();
    }

    private static PotionBrewingBridge bridge() {
        return (PotionBrewingBridge) (Object) new PotionBrewing();
    }
}
