package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.DaylightBurningEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.mixin.core.world.entity.PathfinderMobMixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(AbstractSkeleton.class)
public abstract class AbstractSkeletonMixin extends PathfinderMobMixin
        implements DaylightBurningEntityBridge {

    @org.spongepowered.asm.mixin.Unique private boolean shouldBurnInDay = true;

    @Override
    public boolean bridge$shouldBurnInDay() {
        return this.shouldBurnInDay;
    }

    @Override
    public void bridge$setShouldBurnInDay(boolean shouldBurnInDay) {
        this.shouldBurnInDay = shouldBurnInDay;
    }

    @Inject(
            method = "performRangedAttack",
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILHARD,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/monster/AbstractSkeleton;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
    private void arclight$shootBow(
            LivingEntity target,
            float distanceFactor,
            CallbackInfo ci,
            ItemStack itemStack,
            AbstractArrow arrowEntity) {
        EntityShootBowEvent event =
                CraftEventFactory.callEntityShootBowEvent(
                        (AbstractSkeleton) (Object) this,
                        this.getMainHandItem(),
                        null,
                        arrowEntity,
                        InteractionHand.MAIN_HAND,
                        0.8F,
                        true);
        if (event.isCancelled()) {
            event.getProjectile().remove();
            ci.cancel();
            return;
        }
        if (event.getProjectile() != ((EntityBridge) arrowEntity).bridge$getBukkitEntity()) {
            this.playSound(
                    SoundEvents.SKELETON_SHOOT,
                    1.0F,
                    1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
            ci.cancel();
        }
    }
}
