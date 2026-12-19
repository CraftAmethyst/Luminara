package org.craftamethyst.luminara.common.mod.compat.mixin;

import net.minecraft.world.item.crafting.RecipeManager;

import org.apache.logging.log4j.Logger;
import org.craftamethyst.luminara.common.mod.compat.ModIds;
import org.craftamethyst.luminara.common.mod.mixins.annotation.LoadIfMod;
import org.craftamethyst.luminara.common.mod.util.log.ArclightI18nLogger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RecipeManager.class)
@LoadIfMod(modid = ModIds.MODERNFIX, condition = LoadIfMod.ModCondition.ABSENT)
public abstract class RecipeManagerParsingErrorMixin {

    private static final Logger ARCLIGHT_LOGGER = ArclightI18nLogger.getLogger("RecipeManager");

    // Only a logging tweak: if another mod already redirected the same call, let it win instead of
    // aborting the server with an InjectionError.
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
