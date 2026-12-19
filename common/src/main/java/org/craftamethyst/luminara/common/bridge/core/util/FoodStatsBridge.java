package org.craftamethyst.luminara.common.bridge.core.util;

import net.minecraft.world.entity.player.Player;

public interface FoodStatsBridge {
    void bridge$setEntityHuman(Player playerEntity);

    int bridge$getSaturatedRegenRate();

    void bridge$setSaturatedRegenRate(int rate);

    int bridge$getUnsaturatedRegenRate();

    void bridge$setUnsaturatedRegenRate(int rate);

    int bridge$getStarvationRate();

    void bridge$setStarvationRate(int rate);
}
