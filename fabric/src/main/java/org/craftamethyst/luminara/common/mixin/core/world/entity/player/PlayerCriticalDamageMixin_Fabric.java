package org.craftamethyst.luminara.common.mixin.core.world.entity.player;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import org.craftamethyst.luminara.common.bridge.core.util.DamageSourceBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class PlayerCriticalDamageMixin_Fabric {
    @Redirect(
            method = "attack",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean arclight$markCriticalDamage(Entity target, DamageSource source, float amount) {
        Player player = (Player) (Object) this;
        boolean critical =
                player.getAttackStrengthScale(0.5F) > 0.9F
                        && ((Entity) player).fallDistance > 0.0F
                        && !player.onGround()
                        && !player.onClimbable()
                        && !player.isInWater()
                        && !player.hasEffect(MobEffects.BLINDNESS)
                        && !player.isPassenger()
                        && target instanceof LivingEntity
                        && !player.isSprinting();
        ((DamageSourceBridge) source).bridge$setCriticalHit(critical);
        return target.hurt(source, amount);
    }
}
