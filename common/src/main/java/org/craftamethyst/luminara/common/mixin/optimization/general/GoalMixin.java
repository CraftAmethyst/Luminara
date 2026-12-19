package org.craftamethyst.luminara.common.mixin.optimization.general;

import net.minecraft.world.entity.ai.goal.Goal;

import org.craftamethyst.luminara.i18n.ArclightConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Goal.class)
public class GoalMixin {

    @ModifyConstant(method = "reducedTickDelay", constant = @Constant(intValue = 2))
    private static int arclight$goalUpdateInterval(int orig) {
        return ArclightConfig.spec().getOptimization().getGoalSelectorInterval();
    }
}
