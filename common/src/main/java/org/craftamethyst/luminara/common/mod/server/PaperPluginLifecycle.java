package org.craftamethyst.luminara.common.mod.server;

import com.google.common.collect.Iterables;

import io.papermc.paper.plugin.PluginInitializerManager;
import io.papermc.paper.plugin.entrypoint.Entrypoint;
import io.papermc.paper.plugin.entrypoint.LaunchEntryPointHandler;

import joptsimple.OptionParser;
import joptsimple.OptionSet;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.message.Message;
import org.craftamethyst.luminara.common.mod.ArclightCommon;
import org.craftamethyst.luminara.common.mod.boot.BannerMessage;
import org.craftamethyst.luminara.common.mod.boot.LuminaraBootstrap;
import org.craftamethyst.luminara.i18n.ArclightLocale;

import java.io.File;

/** Coordinates Paper plugin discovery with the server's registry bootstrap. */
public final class PaperPluginLifecycle {

    private static final Object LOCK = new Object();
    private static OptionSet options;
    private static boolean discoveryStarted;
    private static boolean bootstrappersStarted;

    private PaperPluginLifecycle() {}

    public static void registerOptions(OptionParser parser) {
        parser.accepts("bukkit-settings")
                .withRequiredArg()
                .ofType(File.class)
                .defaultsTo(new File("bukkit.yml"));
        parser.accepts("commands-settings")
                .withRequiredArg()
                .ofType(File.class)
                .defaultsTo(new File("commands.yml"));
        parser.accepts("spigot-settings")
                .withRequiredArg()
                .ofType(File.class)
                .defaultsTo(new File("spigot.yml"));
        parser.accepts("plugins")
                .withRequiredArg()
                .ofType(File.class)
                .defaultsTo(new File("plugins"));
        parser.accepts("add-plugin").withRequiredArg().ofType(File.class);
        parser.accepts("add-extra-plugin-jar").withRequiredArg().ofType(File.class);
    }

    public static OptionSet captureOptions(OptionSet parsedOptions) {
        synchronized (LOCK) {
            if (options != null) {
                throw new IllegalStateException("Server options were parsed more than once");
            }
            options = parsedOptions;
            return options;
        }
    }

    public static OptionSet options() {
        synchronized (LOCK) {
            if (options == null) {
                throw new IllegalStateException(
                        "Paper plugin options were not parsed before server bootstrap");
            }
            return options;
        }
    }

    public static void discover() {
        if (!ArclightCommon.api().isDedicatedServerEnvironment()) {
            return;
        }
        synchronized (LOCK) {
            if (discoveryStarted) {
                return;
            }
            discoveryStarted = true;
            LuminaraBootstrap.configureLogging();
            try {
                io.papermc.paper.configuration.PaperConfigurationDefaults.initialize();
                PluginInitializerManager.load(options());
            } catch (Exception e) {
                throw new IllegalStateException("Failed to discover Paper plugins", e);
            }
            logDiscoveredPlugins();
        }
    }

    private static void logDiscoveredPlugins() {
        // Both Spigot and Paper register here; a Paper bootstrapper isn't a second plugin.
        var providers =
                LaunchEntryPointHandler.INSTANCE.get(Entrypoint.PLUGIN).getRegisteredProviders();
        var logger = LogManager.getLogger("Luminara.Plugins");
        String header =
                ArclightLocale.getInstance().format("server.plugins", Iterables.size(providers));
        logger.info((Message) BannerMessage.styled("§6" + header));
        for (var provider : providers) {
            logger.info(
                    (Message)
                            BannerMessage.styled("§7  - §b" + provider.getMeta().getDisplayName()));
        }
    }

    public static void bootstrap() {
        if (!ArclightCommon.api().isDedicatedServerEnvironment()) {
            return;
        }
        synchronized (LOCK) {
            if (bootstrappersStarted) {
                return;
            }
            if (!discoveryStarted) {
                throw new IllegalStateException(
                        "Paper plugins were not discovered before registry bootstrap");
            }
            bootstrappersStarted = true;
            LaunchEntryPointHandler.enterBootstrappers();
        }
    }
}
