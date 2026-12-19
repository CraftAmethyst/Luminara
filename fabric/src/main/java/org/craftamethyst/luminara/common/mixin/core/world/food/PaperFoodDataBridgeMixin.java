package org.craftamethyst.luminara.common.mixin.core.world.food;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

import org.craftamethyst.luminara.common.bridge.core.util.FoodStatsBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(FoodData.class)
public abstract class PaperFoodDataBridgeMixin implements FoodStatsBridge {
    @Unique private Player arclight$entityHuman;
    @Unique private int arclight$saturatedRegenRate = 10;
    @Unique private int arclight$unsaturatedRegenRate = 80;
    @Unique private int arclight$starvationRate = 80;

    @Override
    public void bridge$setEntityHuman(Player player) {
        arclight$entityHuman = player;
    }

    @Override
    public int bridge$getSaturatedRegenRate() {
        return arclight$saturatedRegenRate;
    }

    @Override
    public void bridge$setSaturatedRegenRate(int rate) {
        arclight$saturatedRegenRate = rate;
    }

    @Override
    public int bridge$getUnsaturatedRegenRate() {
        return arclight$unsaturatedRegenRate;
    }

    @Override
    public void bridge$setUnsaturatedRegenRate(int rate) {
        arclight$unsaturatedRegenRate = rate;
    }

    @Override
    public int bridge$getStarvationRate() {
        return arclight$starvationRate;
    }

    @Override
    public void bridge$setStarvationRate(int rate) {
        arclight$starvationRate = rate;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 10))
    private int arclight$saturatedRegenRate(int defaultRate) {
        return arclight$saturatedRegenRate;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 80, ordinal = 0))
    private int arclight$unsaturatedRegenRate(int defaultRate) {
        return arclight$unsaturatedRegenRate;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 80, ordinal = 1))
    private int arclight$starvationRate(int defaultRate) {
        return arclight$starvationRate;
    }
}
