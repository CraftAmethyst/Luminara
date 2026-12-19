package org.craftamethyst.luminara.common.mixin.core.world.entity.animal;

import net.kyori.adventure.util.TriState;
import net.minecraft.world.entity.animal.Bee;

import org.craftamethyst.luminara.common.bridge.core.entity.passive.BeeEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Bee.class)
public abstract class BeeEntityBridgeMixin implements BeeEntityBridge {
    @Unique private TriState arclight$rollingOverride = TriState.NOT_SET;

    @ModifyVariable(method = "setRolling", at = @At("HEAD"), argsOnly = true)
    private boolean arclight$applyRollingOverride(boolean rolling) {
        return arclight$rollingOverride.toBooleanOrElse(rolling);
    }

    @Override
    public TriState bridge$getRollingOverride() {
        return arclight$rollingOverride;
    }

    @Override
    public void bridge$setRollingOverride(TriState rolling) {
        arclight$rollingOverride = rolling;
        Bee bee = (Bee) (Object) this;
        bee.setRolling(bee.isRolling());
    }
}
