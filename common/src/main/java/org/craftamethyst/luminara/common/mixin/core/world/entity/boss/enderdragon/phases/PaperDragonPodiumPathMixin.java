package org.craftamethyst.luminara.common.mixin.core.world.entity.boss.enderdragon.phases;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperDragonBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DragonHoldingPatternPhase.class)
public abstract class PaperDragonPodiumPathMixin extends AbstractDragonPhaseInstance {
    protected PaperDragonPodiumPathMixin(EnderDragon dragon) {
        super(dragon);
    }

    @Redirect(
            method = "findNewTarget",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;getLocation(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos luminara$useCustomPodium(BlockPos origin) {
        return ((PaperDragonBridge) this.dragon).bridge$getPodium();
    }
}
