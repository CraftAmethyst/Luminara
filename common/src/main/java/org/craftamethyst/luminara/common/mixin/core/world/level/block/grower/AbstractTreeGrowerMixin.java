package org.craftamethyst.luminara.common.mixin.core.world.level.block.grower;

import net.minecraft.core.Holder;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import org.bukkit.TreeType;
import org.craftamethyst.luminara.common.mod.ArclightConstants;
import org.craftamethyst.luminara.common.mod.util.ArclightCaptures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractTreeGrower.class)
public abstract class AbstractTreeGrowerMixin {
    @Redirect(
            method = "growTree",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/core/Holder;value()Ljava/lang/Object;"))
    private Object luminara$captureTreeType(Holder<ConfiguredFeature<?, ?>> holder) {
        ArclightCaptures.captureTreeType(treeType(holder.unwrapKey().orElse(null)));
        return holder.value();
    }

    private static TreeType treeType(ResourceKey<ConfiguredFeature<?, ?>> key) {
        if (key == null) return ArclightConstants.MOD;
        if (key == TreeFeatures.OAK || key == TreeFeatures.OAK_BEES_005) return TreeType.TREE;
        if (key == TreeFeatures.HUGE_RED_MUSHROOM) return TreeType.RED_MUSHROOM;
        if (key == TreeFeatures.HUGE_BROWN_MUSHROOM) return TreeType.BROWN_MUSHROOM;
        if (key == TreeFeatures.JUNGLE_TREE) return TreeType.COCOA_TREE;
        if (key == TreeFeatures.JUNGLE_TREE_NO_VINE) return TreeType.SMALL_JUNGLE;
        if (key == TreeFeatures.PINE) return TreeType.TALL_REDWOOD;
        if (key == TreeFeatures.SPRUCE) return TreeType.REDWOOD;
        if (key == TreeFeatures.ACACIA) return TreeType.ACACIA;
        if (key == TreeFeatures.BIRCH || key == TreeFeatures.BIRCH_BEES_005) return TreeType.BIRCH;
        if (key == TreeFeatures.SUPER_BIRCH_BEES_0002) return TreeType.TALL_BIRCH;
        if (key == TreeFeatures.SWAMP_OAK) return TreeType.SWAMP;
        if (key == TreeFeatures.FANCY_OAK || key == TreeFeatures.FANCY_OAK_BEES_005)
            return TreeType.BIG_TREE;
        if (key == TreeFeatures.JUNGLE_BUSH) return TreeType.JUNGLE_BUSH;
        if (key == TreeFeatures.DARK_OAK) return TreeType.DARK_OAK;
        if (key == TreeFeatures.MEGA_SPRUCE || key == TreeFeatures.MEGA_PINE)
            return TreeType.MEGA_REDWOOD;
        if (key == TreeFeatures.MEGA_JUNGLE_TREE) return TreeType.JUNGLE;
        if (key == TreeFeatures.AZALEA_TREE) return TreeType.AZALEA;
        if (key == TreeFeatures.MANGROVE) return TreeType.MANGROVE;
        if (key == TreeFeatures.TALL_MANGROVE) return TreeType.TALL_MANGROVE;
        if (key == TreeFeatures.CHERRY || key == TreeFeatures.CHERRY_BEES_005)
            return TreeType.CHERRY;
        if (key == TreeFeatures.CRIMSON_FUNGUS || key == TreeFeatures.CRIMSON_FUNGUS_PLANTED)
            return TreeType.CRIMSON_FUNGUS;
        if (key == TreeFeatures.WARPED_FUNGUS || key == TreeFeatures.WARPED_FUNGUS_PLANTED)
            return TreeType.WARPED_FUNGUS;
        return ArclightConstants.MOD;
    }
}
