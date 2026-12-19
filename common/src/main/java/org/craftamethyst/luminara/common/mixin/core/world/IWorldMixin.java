package org.craftamethyst.luminara.common.mixin.core.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;

import org.craftamethyst.luminara.common.bridge.core.world.IWorldBridge;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelAccessor.class)
public interface IWorldMixin extends IWorldBridge {
    default ServerLevel getMinecraftWorld() {
        return this.bridge$getMinecraftWorld();
    }
}
