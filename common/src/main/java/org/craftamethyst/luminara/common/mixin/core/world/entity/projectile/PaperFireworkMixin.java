package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperSpawningEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(FireworkRocketEntity.class)
public abstract class PaperFireworkMixin implements PaperSpawningEntityBridge {
    @Unique private UUID luminara$spawningEntity;

    @Override
    public UUID bridge$getSpawningEntity() {
        return this.luminara$spawningEntity;
    }

    @Override
    public void bridge$setSpawningEntity(UUID id) {
        this.luminara$spawningEntity = id;
    }

    @Inject(
            method =
                    "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN"))
    private void luminara$recordItemUser(
            Level level,
            Entity shooter,
            double x,
            double y,
            double z,
            ItemStack stack,
            CallbackInfo ci) {
        this.luminara$spawningEntity = shooter == null ? null : shooter.getUUID();
    }

    @Inject(
            method =
                    "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;DDDZ)V",
            at = @At("RETURN"))
    private void luminara$recordCrossbowShooter(
            Level level,
            ItemStack stack,
            Entity shooter,
            double x,
            double y,
            double z,
            boolean shotAtAngle,
            CallbackInfo ci) {
        this.luminara$spawningEntity = shooter == null ? null : shooter.getUUID();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void luminara$saveSpawner(CompoundTag tag, CallbackInfo ci) {
        if (this.luminara$spawningEntity != null) {
            tag.putUUID("SpawningEntity", this.luminara$spawningEntity);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void luminara$loadSpawner(CompoundTag tag, CallbackInfo ci) {
        this.luminara$spawningEntity =
                tag.hasUUID("SpawningEntity") ? tag.getUUID("SpawningEntity") : null;
    }
}
