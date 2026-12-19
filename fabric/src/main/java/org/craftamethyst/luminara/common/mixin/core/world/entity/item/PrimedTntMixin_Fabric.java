package org.craftamethyst.luminara.common.mixin.core.world.entity.item;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import org.bukkit.Bukkit;
import org.bukkit.entity.Explosive;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.PrimedTntBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PrimedTnt.class)
public abstract class PrimedTntMixin_Fabric implements PrimedTntBridge {
    public float yield = 4.0F;
    public boolean isIncendiary;

    @Override
    public float bridge$getYield() {
        return this.yield;
    }

    @Override
    public void bridge$setYield(float yield) {
        this.yield = yield;
    }

    @Override
    public boolean bridge$isIncendiary() {
        return this.isIncendiary;
    }

    @Override
    public void bridge$setIncendiary(boolean incendiary) {
        this.isIncendiary = incendiary;
    }

    @Inject(
            method =
                    "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At("RETURN"))
    private void arclight$init(EntityType<? extends PrimedTnt> type, Level level, CallbackInfo ci) {
        this.yield = 4.0F;
        this.isIncendiary = false;
    }

    @Inject(
            method =
                    "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("RETURN"))
    private void arclight$init(
            Level level,
            double x,
            double y,
            double z,
            net.minecraft.world.entity.LivingEntity igniter,
            CallbackInfo ci) {
        this.yield = 4.0F;
        this.isIncendiary = false;
    }

    @Redirect(
            method = "explode",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"))
    private Explosion arclight$primeExplosion(
            Level level,
            net.minecraft.world.entity.Entity source,
            double x,
            double y,
            double z,
            float radius,
            Level.ExplosionInteraction interaction) {
        PrimedTnt tnt = (PrimedTnt) (Object) this;
        ExplosionPrimeEvent event =
                new ExplosionPrimeEvent(
                        (Explosive) ((EntityBridge) (Object) tnt).bridge$getBukkitEntity());
        event.setRadius(this.yield);
        event.setFire(this.isIncendiary);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return null;
        }
        this.yield = event.getRadius();
        this.isIncendiary = event.getFire();
        return level.explode(
                tnt, x, y, z, this.yield, this.isIncendiary, Level.ExplosionInteraction.TNT);
    }
}
