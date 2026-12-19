package org.craftamethyst.luminara.common.mod.compat.mixin;

import net.minecraft.world.item.crafting.RecipeManager;

import org.apache.logging.log4j.Logger;
import org.craftamethyst.luminara.common.mod.compat.ModIds;
import org.craftamethyst.luminara.common.mod.mixins.annotation.LoadIfMod;
import org.craftamethyst.luminara.common.mod.util.log.ArclightI18nLogger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = RecipeManager.class, priority = 2100)
@LoadIfMod(modid = ModIds.MODERNFIX, condition = LoadIfMod.ModCondition.PRESENT)
public abstract class RecipeManagerModernFixMixin {

    private static final Logger ARCLIGHT_LOGGER = ArclightI18nLogger.getLogger("RecipeManager");

    // Not fatal if a future ModernFix changes the target; ModernFix's own redirect then stays.
    @Redirect(
            method = "apply",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V",
                            remap = false),
            require = 0)
    private void arclight$logParsingError(
            org.slf4j.Logger logger, String message, Object recipeId, Object exception) {
        ARCLIGHT_LOGGER.error("recipe.loading.parsing-error", recipeId, exception);
    }
}
