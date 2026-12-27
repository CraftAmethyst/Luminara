package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.LivingEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.ArrayList;
import java.util.Optional;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin_Fabric implements LivingEntityBridge {
    @Unique private boolean luminara$canPickUpLoot = true;
    @Unique private boolean luminara$forceDrops;
    @Unique private int luminara$expToDrop;
    @Unique private EntityRegainHealthEvent.RegainReason luminara$regainReason;
    @Unique private EntityPotionEffectEvent.Cause luminara$effectCause;
    @Unique private EntityPotionEffectEvent.Action luminara$effectAction;

    @Shadow public abstract float getHealth();

    @Shadow public abstract void setHealth(float health);

    @Shadow public abstract void heal(float amount);

    @Shadow public abstract boolean addEffect(MobEffectInstance effect, Entity source);

    @Shadow public abstract boolean removeEffect(MobEffect effect);

    @Shadow public abstract boolean removeAllEffects();

    @Shadow protected int lastHurtByPlayerTime;

    @Shadow protected abstract int getExperienceReward();

    @Shadow protected abstract boolean shouldDropExperience();

    @Shadow protected abstract boolean isAlwaysExperienceDropper();

    @Shadow protected abstract void setItemSlot(EquipmentSlot slot, ItemStack stack);

    @Shadow protected abstract boolean wasExperienceConsumed();

    @Override
    public CraftLivingEntity bridge$getBukkitEntity() {
        return (CraftLivingEntity) ((InternalEntityBridge) this).internal$getBukkitEntity();
    }

    @Override
    public void bridge$setSlot(EquipmentSlot slot, ItemStack stack, boolean silent) {
        setItemSlot(slot, stack);
    }

    @Override
    public void bridge$playEquipSound(
            EquipmentSlot slot, ItemStack oldItem, ItemStack newItem, boolean silent) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (oldItem.isEmpty() && newItem.isEmpty()) return;
        if (ItemStack.isSameItemSameTags(oldItem, newItem) || entity.tickCount == 0) return;
        Equipable equipable = Equipable.get(newItem);
        if (equipable == null || entity.isSpectator() || equipable.getEquipmentSlot() != slot) return;
        if (!entity.level().isClientSide && !entity.isSilent() && !silent) {
            entity.level()
                    .playSound(
                            null,
                            entity.getX(),
                            entity.getY(),
                            entity.getZ(),
                            equipable.getEquipSound(),
                            entity.getSoundSource(),
                            1.0F,
                            1.0F);
        }
        entity.gameEvent(GameEvent.EQUIP);
    }

    @Override
    public boolean bridge$canPickUpLoot() {
        return luminara$canPickUpLoot;
    }

    @Override
    public boolean bridge$isForceDrops() {
        return luminara$forceDrops;
    }

    @Override
    public int bridge$getExpReward() {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level() instanceof ServerLevel
                && !wasExperienceConsumed()
                && (isAlwaysExperienceDropper()
                        || (lastHurtByPlayerTime > 0 && shouldDropExperience()))) {
            return getExperienceReward();
        }
        return 0;
    }

    @Override
    public void bridge$setExpToDrop(int amount) {
        luminara$expToDrop = amount;
    }

    @Override
    public int bridge$getExpToDrop() {
        return luminara$expToDrop;
    }

    @Override
    public void bridge$pushHealReason(EntityRegainHealthEvent.RegainReason reason) {
        luminara$regainReason = reason;
    }

    @Override
    public void bridge$heal(float amount, EntityRegainHealthEvent.RegainReason reason) {
        bridge$pushHealReason(reason);
        EntityRegainHealthEvent.RegainReason eventReason =
                luminara$regainReason == null
                        ? EntityRegainHealthEvent.RegainReason.CUSTOM
                        : luminara$regainReason;
        luminara$regainReason = null;
        EntityRegainHealthEvent event =
                new EntityRegainHealthEvent(bridge$getBukkitEntity(), amount, eventReason);
        if (((EntityBridge) this).bridge$isValid()) Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled()) heal((float) event.getAmount());
    }

    @Override
    public void bridge$pushEffectCause(EntityPotionEffectEvent.Cause cause) {
        luminara$effectCause = cause;
    }

    @Override
    public boolean bridge$addEffect(MobEffectInstance effect, EntityPotionEffectEvent.Cause cause) {
        LivingEntity entity = (LivingEntity) (Object) this;
        MobEffectInstance previous = entity.getEffect(effect.getEffect());
        boolean override = previous != null && new MobEffectInstance(previous).update(effect);
        bridge$pushEffectCause(cause);
        EntityPotionEffectEvent event =
                CraftEventFactory.callEntityPotionEffectChangeEvent(
                        entity,
                        previous,
                        effect,
                        bridge$getEffectCause().orElse(EntityPotionEffectEvent.Cause.UNKNOWN),
                        override);
        if (event.isCancelled()) return false;
        boolean changed = addEffect(effect, null);
        if (changed) {
            luminara$effectAction =
                    previous == null
                            ? EntityPotionEffectEvent.Action.ADDED
                            : EntityPotionEffectEvent.Action.CHANGED;
        }
        return changed;
    }

    @Override
    public boolean bridge$removeEffect(MobEffect effect, EntityPotionEffectEvent.Cause cause) {
        LivingEntity entity = (LivingEntity) (Object) this;
        MobEffectInstance previous = entity.getEffect(effect);
        if (previous == null) return false;
        bridge$pushEffectCause(cause);
        EntityPotionEffectEvent event =
                CraftEventFactory.callEntityPotionEffectChangeEvent(
                        entity,
                        previous,
                        null,
                        bridge$getEffectCause().orElse(EntityPotionEffectEvent.Cause.UNKNOWN));
        if (event.isCancelled()) return false;
        boolean removed = removeEffect(effect);
        if (removed) luminara$effectAction = EntityPotionEffectEvent.Action.REMOVED;
        return removed;
    }

    @Override
    public boolean bridge$removeAllEffects(EntityPotionEffectEvent.Cause cause) {
        LivingEntity entity = (LivingEntity) (Object) this;
        boolean removed = false;
        for (MobEffectInstance effect : new ArrayList<>(entity.getActiveEffects())) {
            removed |= bridge$removeEffect(effect.getEffect(), cause);
        }
        if (removed) luminara$effectAction = EntityPotionEffectEvent.Action.CLEARED;
        return removed;
    }

    @Override
    public Optional<EntityPotionEffectEvent.Cause> bridge$getEffectCause() {
        try {
            return Optional.ofNullable(luminara$effectCause);
        } finally {
            luminara$effectCause = null;
        }
    }

    @Override
    public EntityPotionEffectEvent.Action bridge$getAndResetAction() {
        try {
            return luminara$effectAction;
        } finally {
            luminara$effectAction = null;
        }
    }
}
