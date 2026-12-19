package org.craftamethyst.luminara.common.mixin.core.world.damagesource;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import org.craftamethyst.luminara.common.bridge.core.util.DamageSourceBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import javax.annotation.Nullable;

@Mixin(DamageSource.class)
public abstract class DamageSourceMixin implements DamageSourceBridge {

    private boolean sweep;
    // @formatter:on
    private boolean melting;
    private boolean poison;
    private boolean criticalHit;
    @Nullable private org.bukkit.block.BlockState explodedBlockState;
    private boolean silentDeath;

    // @formatter:off
    @Shadow
    @Nullable
    public Entity getEntity() {
        return null;
    }

    public boolean isSweep() {
        return sweep;
    }

    @Override
    public boolean bridge$isSweep() {
        return isSweep();
    }

    public DamageSource sweep() {
        sweep = true;
        return (DamageSource) (Object) this;
    }

    @Override
    public DamageSource bridge$sweep() {
        return sweep();
    }

    public boolean isMelting() {
        return melting;
    }

    public DamageSource melting() {
        this.melting = true;
        return (DamageSource) (Object) this;
    }

    @Override
    public DamageSource bridge$melting() {
        return melting();
    }

    public boolean isPoison() {
        return poison;
    }

    public DamageSource poison() {
        this.poison = true;
        return (DamageSource) (Object) this;
    }

    @Override
    public DamageSource bridge$poison() {
        return poison();
    }

    @Override
    public boolean bridge$isCriticalHit() {
        return criticalHit;
    }

    @Override
    public void bridge$setCriticalHit(boolean critical) {
        this.criticalHit = critical;
    }

    @Override
    public org.bukkit.block.BlockState bridge$getExplodedBlockState() {
        return explodedBlockState;
    }

    @Override
    public void bridge$setExplodedBlockState(@Nullable org.bukkit.block.BlockState state) {
        this.explodedBlockState = state;
    }

    @Override
    public boolean bridge$isSilentDeath() {
        return silentDeath;
    }

    @Override
    public void bridge$setSilentDeath(boolean silentDeath) {
        this.silentDeath = silentDeath;
    }
}
