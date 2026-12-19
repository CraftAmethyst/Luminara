package org.craftamethyst.luminara.common.mixin.core.world.entity.animal.horse;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperHorseBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractHorse.class)
public abstract class PaperHorseMixin implements PaperHorseBridge {
    @Unique private int luminara$maxDomestication = 100;

    @Shadow
    protected abstract void setFlag(int flag, boolean value);

    @Shadow
    protected abstract boolean getFlag(int flag);

    @Override
    public void bridge$setMaxDomestication(int value) {
        this.luminara$maxDomestication = value;
    }

    @Override
    public void bridge$setForceStanding(boolean standing) {
        this.setFlag(32, standing);
    }

    @Override
    public boolean bridge$isMouthOpen() {
        return this.getFlag(64);
    }

    @Override
    public void bridge$setMouthOpen(boolean open) {
        this.setFlag(64, open);
    }

    @Inject(method = "getMaxTemper", at = @At("HEAD"), cancellable = true)
    private void luminara$maxTemper(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(this.luminara$maxDomestication);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void luminara$saveMaxTemper(CompoundTag tag, CallbackInfo ci) {
        tag.putInt("Bukkit.MaxDomestication", this.luminara$maxDomestication);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void luminara$loadMaxTemper(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Bukkit.MaxDomestication")) {
            this.luminara$maxDomestication = tag.getInt("Bukkit.MaxDomestication");
        }
    }
}
