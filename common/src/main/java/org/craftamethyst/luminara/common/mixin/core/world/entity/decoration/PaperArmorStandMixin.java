package org.craftamethyst.luminara.common.mixin.core.world.entity.decoration;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperArmorStandBridge;
import org.craftamethyst.luminara.common.bridge.core.server.level.ServerLevelBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorStand.class)
public abstract class PaperArmorStandMixin extends LivingEntity implements PaperArmorStandBridge {
    @Unique private boolean luminara$canMove = true;
    @Unique private boolean luminara$canTick = true;
    @Unique private boolean luminara$canTickSetByApi;
    @Unique private boolean luminara$equipmentDirty;

    protected PaperArmorStandMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean bridge$canMove() {
        return this.luminara$canMove;
    }

    @Override
    public void bridge$setCanMove(boolean move) {
        this.luminara$canMove = move;
    }

    @Override
    public boolean bridge$canTick() {
        return this.luminara$canTick;
    }

    @Override
    public void bridge$setCanTick(boolean tick) {
        this.luminara$canTick = tick;
        this.luminara$canTickSetByApi = true;
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        if (this.luminara$canMove) {
            super.move(type, movement);
        }
    }

    @Inject(
            method =
                    "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At("RETURN"))
    private void luminara$configureTicking(
            EntityType<? extends ArmorStand> type, Level level, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel) {
            this.luminara$canTick =
                    ((ServerLevelBridge) serverLevel)
                            .bridge$getPaperConfig()
                            .entities
                            .armorStands
                            .tick;
        }
    }

    @Inject(method = "setItemSlot", at = @At("RETURN"))
    private void luminara$markEquipmentDirty(CallbackInfo ci) {
        this.luminara$equipmentDirty = true;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void luminara$tickIfEnabled(CallbackInfo ci) {
        if (this.luminara$canTick) {
            this.luminara$equipmentDirty = false;
            return;
        }
        // Vanilla pose setters update both the stored pose and its tracked entity data immediately.
        if (this.luminara$equipmentDirty) {
            this.luminara$equipmentDirty = false;
            this.detectEquipmentUpdates();
        }
        ci.cancel();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void luminara$saveTickOverride(CompoundTag tag, CallbackInfo ci) {
        if (this.luminara$canTickSetByApi) {
            tag.putBoolean("Paper.CanTickOverride", this.luminara$canTick);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void luminara$loadTickOverride(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Paper.CanTickOverride")) {
            this.bridge$setCanTick(tag.getBoolean("Paper.CanTickOverride"));
        }
    }
}
