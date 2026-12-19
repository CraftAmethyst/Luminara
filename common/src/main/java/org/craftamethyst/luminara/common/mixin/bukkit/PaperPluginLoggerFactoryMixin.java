package org.craftamethyst.luminara.common.mixin.bukkit;

import com.destroystokyo.paper.utils.PaperPluginLogger;

import io.papermc.paper.plugin.configuration.PluginMeta;

import org.craftamethyst.luminara.common.mod.util.log.ArclightPluginLogger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import java.util.logging.LogManager;
import java.util.logging.Logger;

@Mixin(value = PaperPluginLogger.class, remap = false)
public abstract class PaperPluginLoggerFactoryMixin {

    @Overwrite(remap = false)
    public static Logger getLogger(PluginMeta meta) {
        String name = meta.getLoggerPrefix();
        if (name == null) name = meta.getName();

        Logger logger = ArclightPluginLogger.createDirectLogger(name);
        LogManager manager = LogManager.getLogManager();
        if (!manager.addLogger(logger)) {
            logger = manager.getLogger(name);
        }
        return logger;
    }
}
