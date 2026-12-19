package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Witch;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Witch.class)
public interface WitchDrinkingAccess {
    @Accessor("SPEED_MODIFIER_DRINKING")
    static AttributeModifier bridge$drinkingSpeedModifier() {
        throw new AssertionError();
    }
}
