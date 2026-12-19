package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;

import org.craftamethyst.luminara.common.bridge.core.entity.projectile.DamagingProjectileEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractHurtingProjectile.class)
public abstract class AbstractHurtingProjectileMixin_Fabric
        implements DamagingProjectileEntityBridge {
    @Shadow public double xPower;

    @Shadow public double yPower;

    @Shadow public double zPower;

    public float bukkitYield = 1.0F;
    public boolean isIncendiary = true;

    @Override
    public float bridge$getBukkitYield() {
        return this.bukkitYield;
    }

    @Override
    public void bridge$setBukkitYield(float yield) {
        this.bukkitYield = yield;
    }

    @Override
    public boolean bridge$isIncendiary() {
        return this.isIncendiary;
    }

    @Override
    public void bridge$setIncendiary(boolean incendiary) {
        this.isIncendiary = incendiary;
    }

    @Override
    public void bridge$setDirection(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        this.xPower = (x / length) * 0.1D;
        this.yPower = (y / length) * 0.1D;
        this.zPower = (z / length) * 0.1D;
    }
}
