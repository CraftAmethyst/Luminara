package io.papermc.paper.configuration;

/**
 * Initializes Paper 196's declared defaults when the full configuration loader is not included.
 * Call once during server startup before any Paper configuration consumer runs.
 */
public final class PaperConfigurationDefaults {

    private PaperConfigurationDefaults() {}

    public static synchronized void initialize() {
        if (GlobalConfiguration.get() != null) {
            return;
        }

        GlobalConfiguration config = new GlobalConfiguration();
        config.chunkLoadingBasic = config.new ChunkLoadingBasic();
        config.chunkLoadingAdvanced = config.new ChunkLoadingAdvanced();

        config.messages = config.new Messages();
        config.messages.kick = config.messages.new Kick();

        config.timings = config.new Timings();

        config.proxies = config.new Proxies();
        config.proxies.bungeeCord = config.proxies.new BungeeCord();
        config.proxies.velocity = config.proxies.new Velocity();

        config.console = config.new Console();
        config.watchdog = config.new Watchdog();
        config.spamLimiter = config.new SpamLimiter();
        config.unsupportedSettings = config.new UnsupportedSettings();
        config.commands = config.new Commands();
        config.logging = config.new Logging();
        config.scoreboards = config.new Scoreboards();
        config.chunkSystem = config.new ChunkSystem();

        config.itemValidation = config.new ItemValidation();
        config.itemValidation.book = config.itemValidation.new Book();
        config.itemValidation.bookSize = config.itemValidation.new BookSize();

        config.packetLimiter = config.new PacketLimiter();
        config.collisions = config.new Collisions();
        config.playerAutoSave = config.new PlayerAutoSave();
        config.misc = config.new Misc();
        config.misc.chatThreads = config.misc.new ChatThreads();
        config.blockUpdates = config.new BlockUpdates();

        GlobalConfiguration.set(config);
    }
}
