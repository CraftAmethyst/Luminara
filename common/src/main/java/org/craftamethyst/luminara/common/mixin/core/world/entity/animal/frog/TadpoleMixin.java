package org.craftamethyst.luminara.common.mixin.core.world.entity.animal.frog;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.item.ItemStack;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.AgeableEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerWorldBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(Tadpole.class)
public abstract class TadpoleMixin implements AgeableEntityBridge {

    @org.spongepowered.asm.mixin.Unique private boolean ageLocked;

    @Override
    public boolean bridge$isAgeLocked() {
        return this.ageLocked;
    }

    @Override
    public void bridge$setAgeLocked(boolean locked) {
        this.ageLocked = locked;
    }

    @Redirect(
            method = "aiStep",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/animal/frog/Tadpole;setAge(I)V"))
    private void arclight$tickAge(Tadpole tadpole, int age) {
        if (!this.ageLocked) {
            this.setAge(age);
        }
    }

    @Inject(method = "ageUp(I)V", at = @At("HEAD"), cancellable = true)
    private void arclight$ageUp(int seconds, CallbackInfo ci) {
        if (this.ageLocked) {
            ci.cancel();
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void arclight$writeAgeLocked(CompoundTag compound, CallbackInfo ci) {
        compound.putBoolean("AgeLocked", this.ageLocked);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void arclight$readAgeLocked(CompoundTag compound, CallbackInfo ci) {
        this.ageLocked = compound.getBoolean("AgeLocked");
    }

    @Inject(method = "saveToBucketTag", at = @At("RETURN"))
    private void arclight$writeBucketAgeLocked(ItemStack stack, CallbackInfo ci) {
        stack.getOrCreateTag().putBoolean("AgeLocked", this.ageLocked);
    }

    @Inject(method = "loadFromBucketTag", at = @At("RETURN"))
    private void arclight$readBucketAgeLocked(CompoundTag compound, CallbackInfo ci) {
        this.ageLocked = compound.getBoolean("AgeLocked");
    }

    // @formatter:off
    @Shadow
    protected abstract void setAge(int p_218711_);

    // @formatter:on

    @Inject(
            method = "ageUp()V",
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILHARD,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/animal/frog/Tadpole;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
    private void arclight$transform(CallbackInfo ci, ServerLevel serverLevel, Frog frog) {
        if (CraftEventFactory.callEntityTransformEvent(
                        (Tadpole) (Object) this,
                        frog,
                        org.bukkit.event.entity.EntityTransformEvent.TransformReason.METAMORPHOSIS)
                .isCancelled()) {
            this.setAge(0); // Sets the age to 0 for avoid a loop if the event is canceled
            ci.cancel();
        } else {
            ((ServerWorldBridge) serverLevel)
                    .bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason.METAMORPHOSIS);
        }
    }
}
