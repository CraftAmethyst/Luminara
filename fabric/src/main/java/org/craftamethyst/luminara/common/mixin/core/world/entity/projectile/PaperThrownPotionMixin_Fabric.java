package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;

import org.bukkit.craftbukkit.v.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.LivingEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.projectile.PaperThrownPotionBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

@Mixin(ThrownPotion.class)
public abstract class PaperThrownPotionMixin_Fabric implements PaperThrownPotionBridge {
    /** Fabric has no Forge redirect layer; replace the private vanilla effect routine directly. */
    @Overwrite
    private void applySplash(List<MobEffectInstance> effects, @Nullable Entity target) {
        ThrownPotion potion = (ThrownPotion) (Object) this;
        Map<org.bukkit.entity.LivingEntity, Double> affected = new HashMap<>();
        for (LivingEntity victim :
                potion.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                potion.getBoundingBox().inflate(4.0, 2.0, 4.0))) {
            if (victim.isAffectedByPotions()) {
                double distance = potion.distanceToSqr(victim);
                if (distance < 16.0) {
                    affected.put(
                            ((LivingEntityBridge) victim).bridge$getBukkitEntity(),
                            victim == target ? 1.0 : 1.0 - Math.sqrt(distance) / 4.0);
                }
            }
        }
        PotionSplashEvent event = CraftEventFactory.callPotionSplashEvent(potion, affected);
        if (event.isCancelled() || effects == null || effects.isEmpty()) return;
        for (org.bukkit.entity.LivingEntity bukkitVictim : event.getAffectedEntities()) {
            if (!(bukkitVictim instanceof CraftLivingEntity craftVictim)) continue;
            LivingEntity victim = craftVictim.getHandle();
            double intensity = event.getIntensity(bukkitVictim);
            for (MobEffectInstance effect : effects) {
                MobEffect type = effect.getEffect();
                if (!((WorldBridge) potion.level()).bridge$isPvpMode()
                        && potion.getOwner() instanceof ServerPlayer
                        && victim instanceof ServerPlayer
                        && victim != potion.getOwner()) {
                    int id = MobEffect.getId(type);
                    if (id == 2 || id == 4 || id == 7 || id == 15 || id == 17 || id == 18
                            || id == 19) continue;
                }
                if (type.isInstantenous()) {
                    type.applyInstantenousEffect(
                            potion, potion.getOwner(), victim, effect.getAmplifier(), intensity);
                } else {
                    int duration = (int) (intensity * effect.getDuration() + 0.5);
                    if (duration <= 20) continue;
                    ((LivingEntityBridge) victim)
                            .bridge$pushEffectCause(EntityPotionEffectEvent.Cause.POTION_SPLASH);
                    victim.addEffect(
                            new MobEffectInstance(
                                    type,
                                    duration,
                                    effect.getAmplifier(),
                                    effect.isAmbient(),
                                    effect.isVisible()));
                }
            }
        }
    }
}
