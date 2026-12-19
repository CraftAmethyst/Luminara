package org.craftamethyst.luminara.common.mixin.core.world.entity.player;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

import org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerDataBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Player.class)
public abstract class PlayerDataAccessorMixin implements PlayerDataBridge {
    @Shadow @Final protected static EntityDataAccessor<Byte> DATA_PLAYER_MODE_CUSTOMISATION;
    @Shadow @Final @Mutable private GameProfile gameProfile;

    @Accessor("hurtDir")
    protected abstract void arclight$setHurtDir(float direction);

    @Accessor("foodData")
    protected abstract void arclight$setFoodData(FoodData foodData);

    @Invoker("doesEmitEquipEvent")
    protected abstract boolean arclight$invokeDoesEmitEquipEvent(EquipmentSlot slot);

    @Override
    public void bridge$setHurtDir(float direction) {
        arclight$setHurtDir(direction);
    }

    @Override
    public void bridge$setFoodData(FoodData foodData) {
        arclight$setFoodData(foodData);
    }

    @Override
    public boolean bridge$doesEmitEquipEvent(EquipmentSlot slot) {
        return arclight$invokeDoesEmitEquipEvent(slot);
    }

    @Override
    public void bridge$setGameProfile(GameProfile profile) {
        this.gameProfile = profile;
    }

    @Override
    public byte bridge$getSkinParts() {
        return ((Player) (Object) this).getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION);
    }
}
