package org.craftamethyst.luminara.common.mixin.core.world.inventory;

import net.minecraft.world.inventory.AnvilMenu;

import org.craftamethyst.luminara.common.bridge.core.inventory.container.AnvilMenuBridge;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin_Fabric implements AnvilMenuBridge {

    public int maximumRepairCost = 40;

    @Override
    public int bridge$getMaximumRepairCost() {
        return this.maximumRepairCost;
    }

    @Override
    public void bridge$setMaximumRepairCost(int maximumRepairCost) {
        this.maximumRepairCost = maximumRepairCost;
    }
}
