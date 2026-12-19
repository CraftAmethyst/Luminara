package org.craftamethyst.luminara.fabric.mixin.core.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.craftamethyst.luminara.common.bridge.core.block.BlockBridge;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Block.class)
public abstract class BlockMixin_Fabric implements BlockBridge {

    @Override
    public int bridge$getExpDrop(
            BlockState blockState, ServerLevel world, BlockPos blockPos, ItemStack itemStack) {
        return 0;
    }
}
