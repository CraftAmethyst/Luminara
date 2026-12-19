package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.craftamethyst.luminara.common.bridge.core.entity.projectile.PaperProjectileBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Projectile.class)
public abstract class PaperProjectileMixin_Fabric implements PaperProjectileBridge {
    @Shadow
    protected abstract void onHit(HitResult hit);

    @Override
    public void bridge$preOnHit(HitResult hit) {
        var event = CraftEventFactory.callProjectileHitEvent((Projectile) (Object) this, hit);
        if (event == null || !event.isCancelled()) {
            this.onHit(hit);
        }
    }
}
