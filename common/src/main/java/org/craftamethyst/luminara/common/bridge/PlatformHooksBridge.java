package org.craftamethyst.luminara.common.bridge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** Cross-loader calls for Forge-only hooks used by the shared CraftBukkit sources. */
public final class PlatformHooksBridge {
    private static final boolean FORGE_PRESENT =
            isClassPresent("net.minecraftforge.common.MinecraftForge");

    private PlatformHooksBridge() {}

    public static InteractionResult applyBonemeal(UseOnContext context) {
        if (FORGE_PRESENT) {
            try {
                Method method =
                        BoneMealItem.class.getMethod(
                                "applyBonemeal",
                                ItemStack.class,
                                Level.class,
                                BlockPos.class,
                                Player.class);
                Object result =
                        method.invoke(
                                null,
                                context.getItemInHand(),
                                context.getLevel(),
                                context.getClickedPos(),
                                context.getPlayer());
                if (!(result instanceof Boolean applied)) {
                    throw new IllegalStateException(
                            "BoneMealItem.applyBonemeal returned a non-boolean result");
                }
                return applied ? InteractionResult.CONSUME : InteractionResult.PASS;
            } catch (NoSuchMethodException exception) {
                // Fabric does not expose Forge's helper; ItemStack.useOn is the vanilla entry point
                // there.
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException(
                        "Unable to invoke BoneMealItem.applyBonemeal", exception);
            } catch (InvocationTargetException exception) {
                Throwable cause = exception.getCause();
                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw new IllegalStateException("BoneMealItem.applyBonemeal failed", cause);
            }
        }
        return context.getItemInHand().useOn(context);
    }

    public static Biome.ClimateSettings getModifiedClimateSettings(Biome biome) {
        if (FORGE_PRESENT) {
            try {
                Method method = Biome.class.getMethod("getModifiedClimateSettings");
                Object result = method.invoke(biome);
                if (!(result instanceof Biome.ClimateSettings settings)) {
                    throw new IllegalStateException(
                            "Biome.getModifiedClimateSettings returned an invalid result");
                }
                return settings;
            } catch (NoSuchMethodException exception) {
                throw new IllegalStateException(
                        "Forge biome climate hook is unavailable", exception);
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException(
                        "Unable to invoke Biome.getModifiedClimateSettings", exception);
            } catch (InvocationTargetException exception) {
                Throwable cause = exception.getCause();
                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw new IllegalStateException("Biome.getModifiedClimateSettings failed", cause);
            }
        }

        // Fabric has no Forge climate hook; read the vanilla settings without relying on a mapped
        // field name.
        for (Field field : Biome.class.getDeclaredFields()) {
            if (field.getType() == Biome.ClimateSettings.class) {
                try {
                    field.setAccessible(true);
                    return (Biome.ClimateSettings) field.get(biome);
                } catch (IllegalAccessException exception) {
                    throw new IllegalStateException(
                            "Unable to read vanilla biome climate settings", exception);
                }
            }
        }
        throw new IllegalStateException("Biome climate settings field is unavailable");
    }

    private static boolean isClassPresent(String name) {
        try {
            Class.forName(name, false, PlatformHooksBridge.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }
}
