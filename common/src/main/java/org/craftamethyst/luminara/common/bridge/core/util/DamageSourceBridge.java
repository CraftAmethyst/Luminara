package org.craftamethyst.luminara.common.bridge.core.util;

import net.minecraft.world.damagesource.DamageSource;

public interface DamageSourceBridge {
    boolean bridge$isSweep();

    DamageSource bridge$sweep();

    DamageSource bridge$poison();

    DamageSource bridge$melting();

    boolean bridge$isCriticalHit();

    void bridge$setCriticalHit(boolean critical);

    org.bukkit.block.BlockState bridge$getExplodedBlockState();

    void bridge$setExplodedBlockState(org.bukkit.block.BlockState state);

    boolean bridge$isSilentDeath();

    void bridge$setSilentDeath(boolean silentDeath);
}
