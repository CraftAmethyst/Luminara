package org.craftamethyst.luminara.common.mixin.core.world.entity.ai.attributes;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

import org.craftamethyst.luminara.common.bridge.core.entity.ai.attributes.AttributeMapBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Map;

@Mixin(AttributeMap.class)
public abstract class AttributeMapBridgeMixin implements AttributeMapBridge {
    @Shadow @Final private Map<Attribute, AttributeInstance> attributes;

    @Shadow
    private void onAttributeModified(AttributeInstance instance) {}

    @Override
    public void bridge$registerAttribute(Attribute attribute) {
        this.attributes.put(attribute, new AttributeInstance(attribute, this::onAttributeModified));
    }
}
