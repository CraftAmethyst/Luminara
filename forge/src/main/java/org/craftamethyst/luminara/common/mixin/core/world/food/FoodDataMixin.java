package org.craftamethyst.luminara.common.mixin.core.world.food;

import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.LivingEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.util.FoodStatsBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(FoodData.class)
public abstract class FoodDataMixin implements FoodStatsBridge {

    // @formatter:off
    @Shadow public int foodLevel;

    @Shadow public float saturationLevel;

    public int saturatedRegenRate = 10;
    public int unsaturatedRegenRate = 80;
    // @formatter:on
    public int starvationRate = 80;

    @Shadow private int lastFoodLevel;

    private Player entityhuman;

    @Shadow
    public abstract void eat(int foodLevelIn, float foodSaturationModifier);

    public void arclight$constructor() {
        throw new RuntimeException();
    }

    public void arclight$constructor(Player playerEntity) {
        arclight$constructor();
        this.entityhuman = playerEntity;
    }

    @Redirect(
            method =
                    "eat(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V",
            remap = false,
            at =
                    @At(
                            value = "INVOKE",
                            remap = true,
                            target = "Lnet/minecraft/world/food/FoodData;eat(IF)V"))
    private void arclight$foodLevelChange(
            FoodData foodStats,
            int foodLevelIn,
            float foodSaturationModifier,
            Item maybeFood,
            ItemStack stack,
            @Nullable LivingEntity entity) {
        var player =
                this.entityhuman != null ? this.entityhuman : entity instanceof Player p ? p : null;
        if (player == null) {
            foodStats.eat(foodLevelIn, foodSaturationModifier);
            return;
        } else if (this.entityhuman == null) {
            this.entityhuman = player;
        }
        FoodProperties food = maybeFood.getFoodProperties(stack, entity);
        int oldFoodLevel = this.foodLevel;
        FoodLevelChangeEvent event =
                CraftEventFactory.callFoodLevelChangeEvent(
                        player, food.getNutrition() + oldFoodLevel, stack);
        if (!event.isCancelled()) {
            this.eat(event.getFoodLevel() - oldFoodLevel, food.getSaturationModifier());
        }
        ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity().sendHealthUpdate();
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE_ASSIGN", remap = false, target = "Ljava/lang/Math;max(II)I"))
    public void arclight$foodLevelChange2(Player player, CallbackInfo ci) {
        if (entityhuman == null) {
            return;
        }
        FoodLevelChangeEvent event =
                CraftEventFactory.callFoodLevelChangeEvent(
                        entityhuman, Math.max(this.lastFoodLevel - 1, 0));

        if (!event.isCancelled()) {
            this.foodLevel = event.getFoodLevel();
        } else {
            this.foodLevel = this.lastFoodLevel;
        }

        ((ServerPlayer) entityhuman)
                .connection.send(
                        new ClientboundSetHealthPacket(
                                ((ServerPlayerEntityBridge) entityhuman)
                                        .bridge$getBukkitEntity()
                                        .getScaledHealth(),
                                this.foodLevel,
                                this.saturationLevel));
    }

    @Inject(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
    public void arclight$heal(Player player, CallbackInfo ci) {
        if (entityhuman == null) {
            entityhuman = player;
        }
        ((LivingEntityBridge) player)
                .bridge$pushHealReason(EntityRegainHealthEvent.RegainReason.SATIATED);
        ((PlayerEntityBridge) player)
                .bridge$pushExhaustReason(EntityExhaustionEvent.ExhaustionReason.REGEN);
    }

    @Override
    public int bridge$getSaturatedRegenRate() {
        return saturatedRegenRate;
    }

    @Override
    public void bridge$setSaturatedRegenRate(int rate) {
        saturatedRegenRate = rate;
    }

    @Override
    public int bridge$getUnsaturatedRegenRate() {
        return unsaturatedRegenRate;
    }

    @Override
    public void bridge$setUnsaturatedRegenRate(int rate) {
        unsaturatedRegenRate = rate;
    }

    @Override
    public int bridge$getStarvationRate() {
        return starvationRate;
    }

    @Override
    public void bridge$setStarvationRate(int rate) {
        starvationRate = rate;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 10))
    private int arclight$saturatedRegenRate(int defaultRate) {
        return saturatedRegenRate;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 80, ordinal = 0))
    private int arclight$unsaturatedRegenRate(int defaultRate) {
        return unsaturatedRegenRate;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 80, ordinal = 1))
    private int arclight$starvationRate(int defaultRate) {
        return starvationRate;
    }

    public void bridge$setEntityHuman(Player playerEntity) {
        this.entityhuman = playerEntity;
    }
}
