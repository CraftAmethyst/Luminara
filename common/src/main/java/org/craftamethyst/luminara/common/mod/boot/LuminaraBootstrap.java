package org.craftamethyst.luminara.common.mod.boot;

import com.google.gson.internal.bind.TypeAdapters;
import com.google.gson.reflect.TypeToken;

import io.izzel.arclight.api.ArclightVersion;
import io.izzel.arclight.api.Unsafe;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.config.plugins.util.PluginRegistry;
import org.apache.logging.log4j.message.Message;
import org.craftamethyst.luminara.common.mod.util.log.LuminaraMinecraftFormattingConverter;
import org.craftamethyst.luminara.common.util.EnumHelper;
import org.craftamethyst.luminara.i18n.ArclightConfig;
import org.craftamethyst.luminara.i18n.LuminaraVersion;

import java.lang.reflect.Field;

public final class LuminaraBootstrap {

    private static boolean platformApplied;
    private static boolean gsonEnumFactoryApplied;
    private static boolean loggingConfigured;

    private LuminaraBootstrap() {}

    public static synchronized void applyPlatform() {
        if (platformApplied) {
            return;
        }
        try {
            ArclightVersion.current();
        } catch (IllegalStateException notSet) {
            ArclightVersion.setVersion(ArclightVersion.TRIALS);
        }
        if (System.getProperty("arclight.version") == null) {
            System.setProperty("arclight.version", LuminaraVersion.version());
        }
        platformApplied = true;
    }

    // Plugin discovery can run before the loader's mod initializer.
    public static synchronized void configureLogging() {
        if (loggingConfigured) {
            return;
        }
        PluginRegistry.getInstance()
                .loadFromBundle(
                        0x4c554d494e4152L,
                        LuminaraMinecraftFormattingConverter.class.getClassLoader());
        ArclightConfig.applyLogging();
        loggingConfigured = true;
    }

    // Gson's stock enum factory rejects the constants Luminara adds to the Bukkit enums.
    public static synchronized void installGsonEnumFactory() {
        if (gsonEnumFactoryApplied) {
            return;
        }
        TypeAdapters.ENUM_FACTORY.create(null, TypeToken.get(Object.class));
        Field field;
        try {
            field = TypeAdapters.class.getDeclaredField("ENUM_FACTORY");
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(
                    "Unsupported Gson TypeAdapters for Minecraft 1.20.1 / Forge 47", e);
        }
        Unsafe.putObjectVolatile(
                Unsafe.staticFieldBase(field),
                Unsafe.staticFieldOffset(field),
                new EnumTypeFactory());
        gsonEnumFactoryApplied = true;
    }

    public static void logBanner(String loader, String loaderVersion) {
        Message banner =
                BannerMessage.styled(
                        """
                          &1______                   _____
                          &9___  / ____  ________ ______(_)____________ _____________ _
                          &3__  /  _  / / /_  __ `__ \\_  /__  __ \\  __ `/_  ___/  __ `/
                          &6_  /___/ /_/ /_  / / / / /  / _  / / / /_/ /_  /   / /_/ /
                          &e/_____/\\__,_/ /_/ /_/ /_//_/  /_/ /_/\\__,_/ /_/    \\__,_/
                        """);
        LogManager.getLogger("Luminara.Banner").info(banner);
        Message details =
                BannerMessage.styled(
                        """
                          &e%s &7(Trials %s)
                          &eMinecraft &6%s  &7|  &e%s &6%s  &7|  &eJava &6%s\
                        """
                                .formatted(
                                        LuminaraVersion.version(),
                                        LuminaraVersion.minecraftVersion(),
                                        LuminaraVersion.minecraftVersion(),
                                        loader,
                                        loaderVersion,
                                        Runtime.version().feature()));
        LogManager.getLogger("Luminara.Banner.Details").info(details);
    }

    public static void warmUpEnumHelper() {
        Unsafe.ensureClassInitialized(EnumHelper.class);
    }

    // Reflective on purpose: Forge owns org.apache.logging.log4j, so linking against the JUL
    // bridge directly throws NoClassDefFoundError when a plugin loads.
    public static boolean isJulBridgeActive() {
        return java.util.logging.LogManager.getLogManager()
                .getClass()
                .getName()
                .equals("org.apache.logging.log4j.jul.LogManager");
    }
}
