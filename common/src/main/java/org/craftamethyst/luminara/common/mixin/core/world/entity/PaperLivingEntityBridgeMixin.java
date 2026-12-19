package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.kyori.adventure.util.TriState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.craftamethyst.luminara.common.bridge.core.entity.PaperLivingEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mixin(LivingEntity.class)
public abstract class PaperLivingEntityBridgeMixin implements PaperLivingEntityBridge {
    @Unique private TriState arclight$paperFrictionState = TriState.NOT_SET;
    @Unique private boolean arclight$canPickupItems;
    @Unique private boolean arclight$collidable = true;
    @Unique private final Set<UUID> arclight$collidableExemptions = new HashSet<>();
    @Unique private int arclight$shieldBlockingDelay = 5;
    @Unique private org.bukkit.craftbukkit.v.attribute.CraftAttributeMap arclight$craftAttributes;

    @Unique
    private org.bukkit.craftbukkit.v.attribute.CraftAttributeMap arclight$getCraftAttributes() {
        if (arclight$craftAttributes == null) {
            arclight$craftAttributes =
                    new org.bukkit.craftbukkit.v.attribute.CraftAttributeMap(
                            ((LivingEntity) (Object) this).getAttributes());
        }
        return arclight$craftAttributes;
    }

    @Shadow private boolean discardFriction;

    @Shadow
    protected abstract SoundEvent getHurtSound(DamageSource source);

    @Shadow
    protected abstract SoundEvent getDeathSound();

    @Shadow
    protected abstract SoundEvent getDrinkingSound(ItemStack item);

    @Shadow
    protected abstract SoundEvent getEatingSound(ItemStack item);

    @Shadow
    protected abstract float getSoundVolume();

    @Shadow
    public abstract LivingEntity.Fallsounds getFallSounds();

    @Shadow protected net.minecraft.world.entity.player.Player lastHurtByPlayer;
    @Shadow protected int lastHurtByPlayerTime;
    @Shadow protected LivingEntity lastHurtByMob;

    @Override
    public void bridge$setLastHurtByPlayer(ServerPlayer player) {
        lastHurtByPlayer = player;
        lastHurtByMob = player;
        lastHurtByPlayerTime = player == null ? 0 : 100;
    }

    @Accessor("lastHurtByPlayerTime")
    public abstract void arclight$setLastHurtByPlayerTime(int ticks);

    @Accessor("jumping")
    public abstract boolean arclight$isJumping();

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void arclight$usePaperPickableState(CallbackInfoReturnable<Boolean> cir) {
        if (!arclight$collidable) cir.setReturnValue(false);
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void arclight$usePaperPushableState(CallbackInfoReturnable<Boolean> cir) {
        if (!arclight$collidable) cir.setReturnValue(false);
    }

    @Inject(method = "shouldDiscardFriction", at = @At("HEAD"), cancellable = true)
    private void arclight$usePaperFrictionState(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(!arclight$paperFrictionState.toBooleanOrElse(!discardFriction));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void arclight$savePaperFrictionState(CompoundTag tag, CallbackInfo ci) {
        if (arclight$paperFrictionState != TriState.NOT_SET) {
            tag.putString("Paper.FrictionState", arclight$paperFrictionState.toString());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void arclight$loadPaperFrictionState(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Paper.FrictionState")) {
            String state = tag.getString("Paper.FrictionState");
            try {
                arclight$paperFrictionState = TriState.valueOf(state);
            } catch (Exception ignored) {
                com.mojang.logging.LogUtils.getLogger()
                        .error("Unknown friction state " + state + " for " + this);
            }
        } else {
            arclight$paperFrictionState = TriState.NOT_SET;
        }
    }

    @Override
    public void bridge$setLastHurtByPlayerTime(int ticks) {
        arclight$setLastHurtByPlayerTime(ticks);
    }

    @Override
    public boolean bridge$isJumping() {
        return arclight$isJumping();
    }

    @Override
    public boolean bridge$shouldDiscardFriction() {
        return !arclight$paperFrictionState.toBooleanOrElse(!discardFriction);
    }

    @Override
    public TriState bridge$getFrictionState() {
        return arclight$paperFrictionState;
    }

    @Override
    public void bridge$setFrictionState(TriState state) {
        arclight$paperFrictionState = state;
    }

    @Override
    public byte bridge$getEquipmentBreakEvent(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> 47;
            case OFFHAND -> 48;
            case FEET -> 49;
            case LEGS -> 50;
            case CHEST -> 51;
            case HEAD -> 52;
        };
    }

    @Override
    public EntityHitResult bridge$getTargetEntity(int maxDistance) {
        LivingEntity self = (LivingEntity) (Object) this;
        Vec3 start = self.getEyePosition(1.0F);
        Vec3 end = start.add(self.getViewVector(1.0F).scale(maxDistance));
        AABB bounds = self.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0D);
        return ProjectileUtil.getEntityHitResult(
                self,
                start,
                end,
                bounds,
                entity -> !entity.isSpectator() && entity.isPickable(),
                maxDistance * (double) maxDistance);
    }

    @Override
    public int bridge$getMaximumAir() {
        return ((org.craftamethyst.luminara.common.bridge.core.entity.PaperEntityBridge)
                        (Object) this)
                .bridge$getMaxAirSupply();
    }

    @Override
    public void bridge$setMaximumAir(int ticks) {
        ((org.craftamethyst.luminara.common.bridge.core.entity.PaperEntityBridge) (Object) this)
                .bridge$setMaxAirSupply(ticks);
    }

    @Override
    public void bridge$setCanPickupItems(boolean pickup) {
        arclight$canPickupItems = pickup;
    }

    @Override
    public boolean bridge$canPickupItems() {
        return arclight$canPickupItems;
    }

    @Override
    public void bridge$setCollidable(boolean collidable) {
        arclight$collidable = collidable;
    }

    @Override
    public boolean bridge$isCollidable() {
        return arclight$collidable;
    }

    @Override
    public Set<UUID> bridge$getCollidableExemptions() {
        return arclight$collidableExemptions;
    }

    @Override
    public int bridge$getShieldBlockingDelay() {
        return arclight$shieldBlockingDelay;
    }

    @Override
    public void bridge$setShieldBlockingDelay(int delay) {
        arclight$shieldBlockingDelay = delay;
    }

    @Override
    public boolean bridge$canCollideWithBukkit(Entity entity) {
        LivingEntity self = (LivingEntity) (Object) this;
        return self.isPushable()
                && arclight$collidable != arclight$collidableExemptions.contains(entity.getUUID());
    }

    @Override
    public AttributeInstance bridge$getAttribute(Attribute attribute) {
        return arclight$getCraftAttributes().getAttribute(attribute);
    }

    @Override
    public void bridge$registerAttribute(Attribute attribute) {
        arclight$getCraftAttributes().registerAttribute(attribute);
    }

    @Override
    public SoundEvent bridge$getHurtSound(DamageSource source) {
        return getHurtSound(source);
    }

    @Override
    public SoundEvent bridge$getDeathSound() {
        return getDeathSound();
    }

    @Override
    public SoundEvent bridge$getFallDamageSound(int fallHeight) {
        return fallHeight > 4 ? getFallSounds().big() : getFallSounds().small();
    }

    @Override
    public SoundEvent bridge$getDrinkingSound(ItemStack item) {
        return getDrinkingSound(item);
    }

    @Override
    public SoundEvent bridge$getEatingSound(ItemStack item) {
        return getEatingSound(item);
    }

    @Override
    public float bridge$getDeathSoundVolume() {
        return getSoundVolume();
    }
}
