package org.craftamethyst.luminara.common.bridge.core.world.item.alchemy;

import io.papermc.paper.potion.PotionMix;

import org.bukkit.NamespacedKey;

public interface PotionBrewingBridge {
    Object bridge$addPotionMix(PotionMix mix);

    void bridge$removePotionMix(NamespacedKey key);

    void bridge$resetPotionMixes();
}
