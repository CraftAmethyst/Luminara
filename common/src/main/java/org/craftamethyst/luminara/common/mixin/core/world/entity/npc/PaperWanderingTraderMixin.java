package org.craftamethyst.luminara.common.mixin.core.world.entity.npc;

import net.minecraft.world.entity.npc.WanderingTrader;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperTraderBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

@Mixin(WanderingTrader.class)
public abstract class PaperWanderingTraderMixin implements PaperTraderBridge {
    @Unique private boolean luminara$canDrinkPotion = true;
    @Unique private boolean luminara$canDrinkMilk = true;

    @Override
    public boolean bridge$canDrinkPotion() {
        return this.luminara$canDrinkPotion;
    }

    @Override
    public void bridge$setCanDrinkPotion(boolean value) {
        this.luminara$canDrinkPotion = value;
    }

    @Override
    public boolean bridge$canDrinkMilk() {
        return this.luminara$canDrinkMilk;
    }

    @Override
    public void bridge$setCanDrinkMilk(boolean value) {
        this.luminara$canDrinkMilk = value;
    }

    @ModifyArg(
            method = "registerGoals",
            index = 3,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/ai/goal/UseItemGoal;<init>(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/sounds/SoundEvent;Ljava/util/function/Predicate;)V",
                            ordinal = 0))
    private Predicate<WanderingTrader> luminara$checkPotion(Predicate<WanderingTrader> vanilla) {
        return trader -> this.luminara$canDrinkPotion && vanilla.test(trader);
    }

    @ModifyArg(
            method = "registerGoals",
            index = 3,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/ai/goal/UseItemGoal;<init>(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/sounds/SoundEvent;Ljava/util/function/Predicate;)V",
                            ordinal = 1))
    private Predicate<WanderingTrader> luminara$checkMilk(Predicate<WanderingTrader> vanilla) {
        return trader -> this.luminara$canDrinkMilk && vanilla.test(trader);
    }
}
