package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import org.craftamethyst.luminara.common.bridge.core.entity.projectile.ArrowEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractArrow.class)
public abstract class ArrowEntityBridgeMixin implements ArrowEntityBridge {
    @Shadow public int life;

    @Shadow
    protected abstract ItemStack getPickupItem();

    @Override
    public ItemStack bridge$getPickupItem() {
        return getPickupItem();
    }

    @Override
    public int bridge$getLifetimeTicks() {
        return life;
    }

    @Override
    public void bridge$setLifetimeTicks(int ticks) {
        life = ticks;
    }
}
