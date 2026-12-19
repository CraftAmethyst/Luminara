package org.craftamethyst.luminara.common.bridge.bukkit.block;

import com.destroystokyo.paper.block.BlockSoundGroup;

import org.bukkit.block.Block;

public interface CraftBlockSoundGroupBridge extends Block {
    @Override
    @Deprecated(forRemoval = true)
    @SuppressWarnings("removal")
    default BlockSoundGroup getSoundGroup() {
        return (BlockSoundGroup) getBlockSoundGroup();
    }
}
