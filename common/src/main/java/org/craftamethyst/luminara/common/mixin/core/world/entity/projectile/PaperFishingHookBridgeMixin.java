package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.projectile.FishingHookBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
public abstract class PaperFishingHookBridgeMixin implements FishingHookBridge {

    @Shadow private int nibble;
    @Shadow private int timeUntilHooked;
    @Shadow @Final private int lureSpeed;

    @Accessor("timeUntilLured")
    @Override
    public abstract int bridge$getTimeUntilLured();

    @Accessor("timeUntilLured")
    @Override
    public abstract void bridge$setTimeUntilLured(int ticks);

    @Accessor("outOfWaterTime")
    public abstract int bridge$getOutOfWaterTime();

    @Invoker("calculateOpenWater")
    public abstract boolean bridge$calculateOpenWater(BlockPos pos);

    @Override
    public boolean bridge$isInOpenWater() {
        FishingHook hook = (FishingHook) (Object) this;
        return this.bridge$getOutOfWaterTime() < 10
                && this.bridge$calculateOpenWater(hook.blockPosition());
    }

    @Inject(method = "catchingFish", at = @At("RETURN"))
    private void arclight$modifyWaitingTime(BlockPos blockPos, CallbackInfo ci) {
        if (this.nibble <= 0 && this.timeUntilHooked <= 0 && this.bridge$getTimeUntilLured() <= 0) {
            this.bridge$setTimeUntilLured(
                    Mth.nextInt(
                            ((PaperEntityBridge) (Object) this).bridge$getRandom(),
                            this.bridge$getMinWaitTime(),
                            this.bridge$getMaxWaitTime()));
            this.bridge$setTimeUntilLured(
                    this.bridge$getTimeUntilLured()
                            - (this.bridge$getApplyLure() ? this.lureSpeed * 20 * 5 : 0));
        }
    }

    @Redirect(
            method = "catchingFish",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;isRainingAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean arclight$rainInfluenced(Level level, BlockPos pos) {
        return this.bridge$isRainInfluenced() && level.isRainingAt(pos);
    }

    @Redirect(
            method = "catchingFish",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean arclight$skyInfluenced(Level level, BlockPos pos) {
        return this.bridge$isSkyInfluenced() && level.canSeeSky(pos);
    }

    @Redirect(
            method = "catchingFish",
            at =
                    @At(
                            value = "INVOKE",
                            ordinal = 2,
                            target =
                                    "Lnet/minecraft/util/Mth;nextFloat(Lnet/minecraft/util/RandomSource;FF)F"))
    private float arclight$lureAngleParam(RandomSource random, float minAngle, float maxAngle) {
        return Mth.nextFloat(random, this.bridge$getMinLureAngle(), this.bridge$getMaxLureAngle());
    }

    @Redirect(
            method = "catchingFish",
            at =
                    @At(
                            value = "INVOKE",
                            ordinal = 2,
                            target =
                                    "Lnet/minecraft/util/Mth;nextInt(Lnet/minecraft/util/RandomSource;II)I"))
    private int arclight$lureTimeParam(RandomSource random, int minTime, int maxTime) {
        return Mth.nextInt(random, this.bridge$getMinLureTime(), this.bridge$getMaxLureTime());
    }

    // Paper fishing controls are stored on the FishingHook instance.
    @Unique private int minWaitTime = 100;
    @Unique private int maxWaitTime = 600;
    @Unique private int minLureTime = 20;
    @Unique private int maxLureTime = 80;
    @Unique private float minLureAngle = 0.0F;
    @Unique private float maxLureAngle = 360.0F;
    @Unique private boolean skyInfluenced = true;
    @Unique private boolean rainInfluenced = true;
    @Unique private boolean applyLure = true;

    @Override
    public int bridge$getMinWaitTime() {
        return this.minWaitTime;
    }

    @Override
    public void bridge$setMinWaitTime(int value) {
        this.minWaitTime = value;
    }

    @Override
    public int bridge$getMaxWaitTime() {
        return this.maxWaitTime;
    }

    @Override
    public void bridge$setMaxWaitTime(int value) {
        this.maxWaitTime = value;
    }

    @Override
    public int bridge$getMinLureTime() {
        return this.minLureTime;
    }

    @Override
    public void bridge$setMinLureTime(int value) {
        this.minLureTime = value;
    }

    @Override
    public int bridge$getMaxLureTime() {
        return this.maxLureTime;
    }

    @Override
    public void bridge$setMaxLureTime(int value) {
        this.maxLureTime = value;
    }

    @Override
    public float bridge$getMinLureAngle() {
        return this.minLureAngle;
    }

    @Override
    public void bridge$setMinLureAngle(float value) {
        this.minLureAngle = value;
    }

    @Override
    public float bridge$getMaxLureAngle() {
        return this.maxLureAngle;
    }

    @Override
    public void bridge$setMaxLureAngle(float value) {
        this.maxLureAngle = value;
    }

    @Override
    public boolean bridge$isSkyInfluenced() {
        return this.skyInfluenced;
    }

    @Override
    public void bridge$setSkyInfluenced(boolean value) {
        this.skyInfluenced = value;
    }

    @Override
    public boolean bridge$isRainInfluenced() {
        return this.rainInfluenced;
    }

    @Override
    public void bridge$setRainInfluenced(boolean value) {
        this.rainInfluenced = value;
    }

    @Override
    public boolean bridge$getApplyLure() {
        return this.applyLure;
    }

    @Override
    public void bridge$setApplyLure(boolean value) {
        this.applyLure = value;
    }
}
