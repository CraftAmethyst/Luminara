package org.craftamethyst.luminara.common.mixin.core.world.entity.boss.wither;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperWitherBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WitherBoss.class)
public abstract class PaperWitherMixin extends Monster implements PaperWitherBridge {
    @Unique private boolean luminara$canPortal;

    protected PaperWitherMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public void bridge$setCanTravelThroughPortals(boolean value) {
        this.luminara$canPortal = value;
    }

    @Inject(method = "canChangeDimensions", at = @At("HEAD"), cancellable = true)
    private void luminara$allowPortals(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(this.luminara$canPortal && super.canChangeDimensions());
    }
}
