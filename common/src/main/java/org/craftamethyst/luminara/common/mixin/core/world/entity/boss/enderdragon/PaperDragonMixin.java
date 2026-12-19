package org.craftamethyst.luminara.common.mixin.core.world.entity.boss.enderdragon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;

import org.craftamethyst.luminara.common.bridge.core.entity.PaperDragonBridge;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnderDragon.class)
public abstract class PaperDragonMixin implements PaperDragonBridge {
    @Unique private BlockPos luminara$podium;

    @Override
    public BlockPos bridge$getPodium() {
        return this.luminara$podium != null
                ? this.luminara$podium
                : EndPodiumFeature.getLocation(((EnderDragon) (Object) this).getFightOrigin());
    }

    @Override
    public void bridge$setPodium(@Nullable BlockPos pos) {
        this.luminara$podium = pos;
    }

    @Redirect(
            method = {"getHeadPartYOffset", "getHeadLookVector"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;getLocation(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos luminara$useCustomPodium(BlockPos origin) {
        return this.bridge$getPodium();
    }
}
