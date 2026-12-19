package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.world.entity.Mob;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperMobBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Mob.class)
public abstract class PaperMobBridgeMixin implements PaperMobBridge {
    @Shadow private boolean persistenceRequired;

    @Override
    public void bridge$setPersistenceRequired(boolean required) {
        persistenceRequired = required;
    }
}
