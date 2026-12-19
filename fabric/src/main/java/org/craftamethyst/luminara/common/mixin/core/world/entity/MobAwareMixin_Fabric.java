package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.DaylightBurningEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.MobEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.PaperSpawningEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobAwareMixin_Fabric implements MobEntityBridge {

    @Unique public boolean aware;

    @Override
    public void bridge$setAware(boolean aware) {
        this.aware = aware;
    }

    @Override
    public boolean bridge$isAware() {
        return this.aware;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void arclight$init(EntityType<? extends Mob> type, Level level, CallbackInfo ci) {
        this.aware = true;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void arclight$writeAware(CompoundTag compound, CallbackInfo ci) {
        compound.putBoolean("Bukkit.Aware", this.aware);
        if (this instanceof DaylightBurningEntityBridge daylightBurningEntity) {
            compound.putBoolean(
                    "Paper.ShouldBurnInDay", daylightBurningEntity.bridge$shouldBurnInDay());
        }
        if (this instanceof PaperSpawningEntityBridge spawningEntityBridge) {
            java.util.UUID spawningEntity = spawningEntityBridge.bridge$getSpawningEntity();
            if (spawningEntity != null) compound.putUUID("Paper.SpawningEntity", spawningEntity);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void arclight$readAware(CompoundTag compound, CallbackInfo ci) {
        if (compound.contains("Bukkit.Aware")) {
            this.aware = compound.getBoolean("Bukkit.Aware");
        }
        if (this instanceof DaylightBurningEntityBridge daylightBurningEntity
                && compound.contains("Paper.ShouldBurnInDay")) {
            daylightBurningEntity.bridge$setShouldBurnInDay(
                    compound.getBoolean("Paper.ShouldBurnInDay"));
        }
        if (this instanceof PaperSpawningEntityBridge spawningEntityBridge) {
            java.util.UUID spawningEntity =
                    compound.hasUUID("Paper.SpawningEntity")
                            ? compound.getUUID("Paper.SpawningEntity")
                            : null;
            spawningEntityBridge.bridge$setSpawningEntity(spawningEntity);
        }
    }

    @Inject(method = "serverAiStep", cancellable = true, at = @At("HEAD"))
    private void arclight$unaware(CallbackInfo ci) {
        if (!this.aware) {
            Mob mob = (Mob) (Object) this;
            mob.setNoActionTime(mob.getNoActionTime() + 1);
            ci.cancel();
        }
    }
}
