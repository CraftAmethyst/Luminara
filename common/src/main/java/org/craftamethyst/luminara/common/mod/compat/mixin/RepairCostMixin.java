package org.craftamethyst.luminara.common.mod.compat.mixin;

import net.minecraft.world.inventory.AnvilMenu;

import org.craftamethyst.luminara.common.bridge.core.inventory.container.AnvilMenuBridge;
import org.craftamethyst.luminara.common.mod.compat.ModIds;
import org.craftamethyst.luminara.common.mod.mixins.annotation.LoadIfMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AnvilMenu.class)
@LoadIfMod(modid = ModIds.APOTHEOSIS, condition = LoadIfMod.ModCondition.ABSENT)
public abstract class RepairCostMixin {

    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40), require = 0)
    private int arclight$maximumRepairCost(int raw) {
        return ((AnvilMenuBridge) (Object) this).bridge$getMaximumRepairCost();
    }

    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 39), require = 0)
    private int arclight$maximumRenameCost(int raw) {
        return ((AnvilMenuBridge) (Object) this).bridge$getMaximumRepairCost() - 1;
    }
}
