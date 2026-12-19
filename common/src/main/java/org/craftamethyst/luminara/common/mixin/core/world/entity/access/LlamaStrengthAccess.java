package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.world.entity.animal.horse.Llama;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Llama.class)
public interface LlamaStrengthAccess {
    @Invoker("setStrength")
    void bridge$setStrength(int strength);
}
