package org.craftamethyst.luminara.common.mixin.core.world.level.block.entity;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.entity.SculkCatalystBlockEntity;

import org.craftamethyst.luminara.common.bridge.core.block.SculkSpreaderBridge;
import org.craftamethyst.luminara.common.bridge.core.tileentity.SculkCatalystListenerBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SculkCatalystBlockEntity.CatalystListener.class)
public class SculkCatalystBlockEntity_CatalystListenerMixin implements SculkCatalystListenerBridge {

    @Shadow @Final SculkSpreader sculkSpreader;

    @Override
    public void bridge$setLevel(Level level) {
        ((SculkSpreaderBridge) this.sculkSpreader).bridge$setLevel(level);
    }
}
