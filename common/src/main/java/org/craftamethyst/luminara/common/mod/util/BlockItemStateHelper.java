package org.craftamethyst.luminara.common.mod.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

public final class BlockItemStateHelper {
    private BlockItemStateHelper() {}

    public static BlockState getBlockState(BlockState state, CompoundTag nbt) {
        StateDefinition<Block, BlockState> stateDefinition = state.getBlock().getStateDefinition();
        for (String key : nbt.getAllKeys()) {
            Property<?> property = stateDefinition.getProperty(key);
            if (property != null) {
                state = updateState(state, property, nbt.get(key).getAsString());
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState updateState(
            BlockState state, Property<T> property, String value) {
        return property.getValue(value)
                .map(parsed -> state.setValue(property, parsed))
                .orElse(state);
    }
}
