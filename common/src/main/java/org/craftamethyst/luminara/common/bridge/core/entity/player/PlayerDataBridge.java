package org.craftamethyst.luminara.common.bridge.core.entity.player;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodData;

public interface PlayerDataBridge {
    byte bridge$getSkinParts();

    void bridge$setGameProfile(com.mojang.authlib.GameProfile profile);

    void bridge$setHurtDir(float direction);

    void bridge$setFoodData(FoodData foodData);

    boolean bridge$doesEmitEquipEvent(EquipmentSlot slot);
}
