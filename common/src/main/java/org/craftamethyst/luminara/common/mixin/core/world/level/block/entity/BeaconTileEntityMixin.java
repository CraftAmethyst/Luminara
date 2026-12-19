package org.craftamethyst.luminara.common.mixin.core.world.level.block.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;

import org.bukkit.craftbukkit.v.potion.CraftPotionUtil;
import org.bukkit.potion.PotionEffect;
import org.craftamethyst.luminara.common.bridge.core.tileentity.BeaconTileEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconTileEntityMixin implements BeaconTileEntityBridge {

    // @formatter:off
    @Shadow @Nullable public MobEffect primaryPower;

    @Shadow public int levels;

    @Shadow @Nullable public MobEffect secondaryPower;

    // @formatter:on

    @Inject(method = "load", at = @At("RETURN"))
    public void arclight$level(CompoundTag compound, CallbackInfo ci) {
        this.levels = compound.getInt("Levels");
    }

    public PotionEffect getPrimaryEffect() {
        return this.primaryPower != null
                ? CraftPotionUtil.toBukkit(
                        new MobEffectInstance(
                                this.primaryPower,
                                this.getLevel(),
                                this.getAmplification(),
                                true,
                                true))
                : null;
    }

    public PotionEffect getSecondaryEffect() {
        return this.hasSecondaryEffect()
                ? CraftPotionUtil.toBukkit(
                        new MobEffectInstance(
                                this.secondaryPower, getLevel(), getAmplification(), true, true))
                : null;
    }

    private byte getAmplification() {
        byte b0 = 0;
        if (this.levels >= 4 && this.primaryPower == this.secondaryPower) {
            b0 = 1;
        }
        return b0;
    }

    private int getLevel() {
        int i = (9 + this.levels * 2) * 20;
        return i;
    }

    private boolean hasSecondaryEffect() {
        if (this.levels >= 4
                && this.primaryPower != this.secondaryPower
                && this.secondaryPower != null) {
            return true;
        }
        return false;
    }

    @Override
    public PotionEffect bridge$getPrimaryEffect() {
        return getPrimaryEffect();
    }

    @Override
    public PotionEffect bridge$getSecondaryEffect() {
        return getSecondaryEffect();
    }

    @org.spongepowered.asm.mixin.Unique private double luminara$effectRange = -1.0D;

    @Override
    public double bridge$getEffectRange() {
        return this.luminara$effectRange < 0.0D ? this.levels * 10 + 10 : this.luminara$effectRange;
    }

    @Override
    public void bridge$setEffectRange(double range) {
        this.luminara$effectRange = range;
    }

    @Override
    public void bridge$resetEffectRange() {
        this.luminara$effectRange = -1.0D;
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void luminara$loadEffectRange(CompoundTag tag, CallbackInfo ci) {
        this.luminara$effectRange =
                tag.contains("Paper.Range") ? tag.getDouble("Paper.Range") : -1.0D;
    }

    @Inject(method = "saveAdditional", at = @At("RETURN"))
    private void luminara$saveEffectRange(CompoundTag tag, CallbackInfo ci) {
        tag.putDouble("Paper.Range", this.luminara$effectRange);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "applyEffects",
            at = @At("STORE"),
            ordinal = 0)
    private static double luminara$applyEffectRange(
            double range,
            net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos,
            int levels,
            MobEffect primary,
            MobEffect secondary) {
        BeaconBlockEntity beacon =
                level.getBlockEntity(pos) instanceof BeaconBlockEntity entity ? entity : null;
        return beacon == null ? range : ((BeaconTileEntityBridge) beacon).bridge$getEffectRange();
    }
}
