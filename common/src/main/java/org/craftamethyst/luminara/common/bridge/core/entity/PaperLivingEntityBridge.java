package org.craftamethyst.luminara.common.bridge.core.entity;

import net.kyori.adventure.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.EntityHitResult;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;

import java.util.Set;
import java.util.UUID;

public interface PaperLivingEntityBridge {
    void bridge$setLastHurtByPlayerTime(int ticks);

    boolean bridge$isJumping();

    boolean bridge$shouldDiscardFriction();

    TriState bridge$getFrictionState();

    void bridge$setFrictionState(TriState state);

    byte bridge$getEquipmentBreakEvent(EquipmentSlot slot);

    EntityHitResult bridge$getTargetEntity(int maxDistance);

    int bridge$getMaximumAir();

    void bridge$setMaximumAir(int ticks);

    void bridge$setCanPickupItems(boolean pickup);

    boolean bridge$canPickupItems();

    void bridge$setCollidable(boolean collidable);

    boolean bridge$isCollidable();

    Set<UUID> bridge$getCollidableExemptions();

    boolean bridge$canCollideWithBukkit(Entity entity);

    int bridge$getShieldBlockingDelay();

    void bridge$setShieldBlockingDelay(int delay);

    AttributeInstance bridge$getAttribute(Attribute attribute);

    void bridge$registerAttribute(Attribute attribute);

    net.minecraft.sounds.SoundEvent bridge$getHurtSound(
            net.minecraft.world.damagesource.DamageSource source);

    net.minecraft.sounds.SoundEvent bridge$getDeathSound();

    net.minecraft.sounds.SoundEvent bridge$getFallDamageSound(int fallHeight);

    net.minecraft.sounds.SoundEvent bridge$getDrinkingSound(
            net.minecraft.world.item.ItemStack item);

    net.minecraft.sounds.SoundEvent bridge$getEatingSound(net.minecraft.world.item.ItemStack item);

    float bridge$getDeathSoundVolume();

    void bridge$setLastHurtByPlayer(net.minecraft.server.level.ServerPlayer player);
}
