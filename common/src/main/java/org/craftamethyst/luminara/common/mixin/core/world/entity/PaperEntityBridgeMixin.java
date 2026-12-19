package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.PaperLivingEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PaperEntityBridgeMixin implements PaperEntityBridge {
    @Unique private boolean arclight$paperPersistentInvisibility;
    @Unique private Integer arclight$paperMaxAirSupply;
    @Unique private Integer arclight$defaultMaxAirSupply;
    @Unique private volatile WatchdogMove arclight$watchdogMove;

    @Accessor("random")
    @Override
    public abstract RandomSource bridge$getRandom();

    @Shadow
    public abstract void setSharedFlag(int flag, boolean value);

    @Inject(method = "move", at = @At("HEAD"))
    private void arclight$watchMove(MoverType type, Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level() instanceof ServerLevel level && level.getServer().isSameThread()) {
            this.arclight$watchdogMove = new WatchdogMove(self.position(), movement);
        }
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void arclight$clearWatchdogMove(MoverType type, Vec3 movement, CallbackInfo ci) {
        this.arclight$watchdogMove = null;
    }

    @Override
    public WatchdogMove bridge$getWatchdogMove() {
        return this.arclight$watchdogMove;
    }

    @Inject(method = "setInvisible", at = @At("HEAD"), cancellable = true)
    private void arclight$preservePersistentInvisibleFlag(boolean invisible, CallbackInfo ci) {
        if (arclight$paperPersistentInvisibility) ci.cancel();
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void arclight$savePaperEntityState(
            CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (arclight$paperPersistentInvisibility) tag.putBoolean("Bukkit.invisible", true);
        Entity self = (Entity) (Object) this;
        self.getMaxAirSupply();
        if (arclight$paperMaxAirSupply != null
                && !arclight$paperMaxAirSupply.equals(arclight$defaultMaxAirSupply)) {
            tag.putInt("Bukkit.MaxAirSupply", arclight$paperMaxAirSupply);
        }
    }

    @Inject(method = "getMaxAirSupply", at = @At("RETURN"), cancellable = true)
    private void arclight$usePaperMaxAirSupply(CallbackInfoReturnable<Integer> cir) {
        int defaultMaxAirSupply = cir.getReturnValue();
        arclight$defaultMaxAirSupply = defaultMaxAirSupply;
        if (arclight$paperMaxAirSupply == null) arclight$paperMaxAirSupply = defaultMaxAirSupply;
        cir.setReturnValue(arclight$paperMaxAirSupply);
    }

    @Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
    private void arclight$usePaperLivingCollision(
            Entity other, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self instanceof net.minecraft.world.entity.LivingEntity
                && !((PaperLivingEntityBridge) (Object) self).bridge$canCollideWithBukkit(other)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void arclight$loadPaperEntityState(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Bukkit.invisible")) {
            arclight$paperPersistentInvisibility = tag.getBoolean("Bukkit.invisible");
            setSharedFlag(5, arclight$paperPersistentInvisibility);
        }
        if (tag.contains("Bukkit.MaxAirSupply")) {
            ((Entity) (Object) this).getMaxAirSupply();
            arclight$paperMaxAirSupply = tag.getInt("Bukkit.MaxAirSupply");
        }
    }

    @Override
    public boolean bridge$isPersistentInvisibility() {
        return arclight$paperPersistentInvisibility;
    }

    @Override
    public void bridge$setPersistentInvisibility(boolean invisible) {
        arclight$paperPersistentInvisibility = invisible;
    }

    @Override
    public int bridge$getMaxAirSupply() {
        return ((Entity) (Object) this).getMaxAirSupply();
    }

    @Override
    public void bridge$setMaxAirSupply(int ticks) {
        ((Entity) (Object) this).getMaxAirSupply();
        arclight$paperMaxAirSupply = ticks;
    }
}
