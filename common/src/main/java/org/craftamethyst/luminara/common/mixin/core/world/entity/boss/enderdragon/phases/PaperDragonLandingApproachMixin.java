package org.craftamethyst.luminara.common.mixin.core.world.entity.boss.enderdragon.phases;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingApproachPhase;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperDragonBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DragonLandingApproachPhase.class)
public abstract class PaperDragonLandingApproachMixin extends AbstractDragonPhaseInstance {
    protected PaperDragonLandingApproachMixin(EnderDragon dragon) {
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
