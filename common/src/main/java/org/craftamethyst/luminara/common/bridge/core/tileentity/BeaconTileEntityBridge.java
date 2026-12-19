package org.craftamethyst.luminara.common.bridge.core.tileentity;

import org.bukkit.potion.PotionEffect;

public interface BeaconTileEntityBridge {
    PotionEffect bridge$getPrimaryEffect();

    PotionEffect bridge$getSecondaryEffect();

    double bridge$getEffectRange();

    void bridge$setEffectRange(double range);

    void bridge$resetEffectRange();
}
