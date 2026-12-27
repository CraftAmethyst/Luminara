package org.craftamethyst.luminara.common.mixin.core.server;

import com.mojang.datafixers.DataFixer;

import io.izzel.arclight.api.ArclightVersion;

import it.unimi.dsi.fastutil.longs.LongIterator;

import joptsimple.OptionSet;

import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.SystemReport;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.*;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.server.level.progress.ChunkProgressListenerFactory;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.profiling.jfr.JvmProfiler;
import net.minecraft.util.thread.ReentrantBlockableEventLoop;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ForcedChunksSavedData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.scoreboard.CraftScoreboardManager;
import org.bukkit.event.world.WorldInitEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.plugin.PluginLoadOrder;
import org.craftamethyst.luminara.common.bridge.bukkit.CraftServerBridge;
import org.craftamethyst.luminara.common.bridge.core.command.ICommandSourceBridge;
import org.craftamethyst.luminara.common.bridge.core.server.MinecraftServerBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.craftamethyst.luminara.common.mod.ArclightConstants;
import org.craftamethyst.luminara.common.mod.metrics.MetricsManager;
import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.craftamethyst.luminara.common.mod.server.BukkitRegistry;
import org.craftamethyst.luminara.common.mod.server.PaperPluginLifecycle;
import org.craftamethyst.luminara.common.mod.update.UpdateChecker;
import org.craftamethyst.luminara.common.mod.util.ArclightCaptures;
import org.craftamethyst.luminara.common.mod.util.PlatformHooks;
import org.craftamethyst.luminara.common.mod.util.ServerShutdownWatchdog;
import org.craftamethyst.luminara.common.mod.util.log.ArclightI18nLogger;
import org.slf4j.Logger;
import org.spigotmc.WatchdogThread;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.io.IOException;
import java.net.Proxy;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin extends ReentrantBlockableEventLoop<TickTask>
        implements MinecraftServerBridge, ICommandSourceBridge {

    private static final int TPS = 20;
    private static final int TICK_TIME = 1000000000 / TPS;
    private static final int SAMPLE_INTERVAL = 100;
    private static final org.apache.logging.log4j.Logger ARCLIGHT_LOGGER =
            ArclightI18nLogger.getLogger("MinecraftServer");

    @Shadow @Final static Logger LOGGER;

    public final double[] recentTps = new double[3];
    @Unique private final Object luminara$tickTimesLock = new Object();
    @Unique private final long[] luminara$tickTimes = new long[100];
    @Unique private int luminara$tickTimesIndex;
    @Unique private int luminara$tickTimesCount;
    @Unique private long luminara$tickStartNanos;

    @Override
    public double[] bridge$getRecentTps() {
        return recentTps.clone();
    }

    @Override
    public long[] bridge$getRecentTickTimes() {
        synchronized (luminara$tickTimesLock) {
            long[] result = new long[luminara$tickTimes.length];
            int start =
                    luminara$tickTimesCount == luminara$tickTimes.length
                            ? luminara$tickTimesIndex
                            : 0;
            for (int i = 0; i < luminara$tickTimesCount; i++) {
                result[i] = luminara$tickTimes[(start + i) % luminara$tickTimes.length];
            }
            return result;
        }
    }

    @Override
    public double bridge$getAverageTickTime() {
        synchronized (luminara$tickTimesLock) {
            if (luminara$tickTimesCount == 0) return 0.0;
            long total = 0L;
            for (int i = 0; i < luminara$tickTimesCount; i++) total += luminara$tickTimes[i];
            return total / (double) luminara$tickTimesCount / 1_000_000.0;
        }
    }

    @Override
    public int bridge$getCurrentTick() {
        return ArclightConstants.currentTick;
    }

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void luminara$startTickTiming(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        luminara$tickStartNanos = System.nanoTime();
    }

    @Inject(method = "tickServer", at = @At("RETURN"))
    private void luminara$finishTickTiming(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        long elapsed = System.nanoTime() - luminara$tickStartNanos;
        synchronized (luminara$tickTimesLock) {
            luminara$tickTimes[luminara$tickTimesIndex] = elapsed;
            luminara$tickTimesIndex = (luminara$tickTimesIndex + 1) % luminara$tickTimes.length;
            luminara$tickTimesCount =
                    Math.min(luminara$tickTimesCount + 1, luminara$tickTimes.length);
        }
    }

    private final Object stopLock = new Object();

    @Shadow @Final public Map<ResourceKey<Level>, ServerLevel> levels;

    @Shadow @Final public Executor executor;

    @Shadow public MinecraftServer.ReloadableResources resources;

    public WorldLoader.DataLoadContext worldLoader;
    public CraftServer server;
    public OptionSet options;
    public ConsoleCommandSender console;
    public RemoteConsoleCommandSender remoteConsole;
    public java.util.Queue<Runnable> processQueue =
            new java.util.concurrent.ConcurrentLinkedQueue<>();
    public int autosavePeriod;
    public Commands vanillaCommandDispatcher;

    @Shadow protected long nextTickTime;

    @Shadow protected WorldData worldData;

    @Shadow @Final protected Services services;

    // @formatter:off
    @Shadow private int tickCount;

    @Shadow private ServerStatus status;

    @Shadow @Nullable private String motd;

    @Shadow private volatile boolean running;

    @Shadow private long lastOverloadWarning;

    @Shadow private boolean mayHaveDelayedTasks;

    @Shadow private long delayedTasksMaxNextTickTime;

    @Shadow private volatile boolean isReady;

    @Shadow private boolean stopped;

    @Shadow private ProfilerFiller profiler;

    @Shadow private float averageTickTime;

    @Shadow @Final private PackRepository packRepository;

    @Shadow @Final private ServerFunctionManager functionManager;

    @Shadow @Final private StructureTemplateManager structureTemplateManager;

    @Shadow private boolean debugCommandProfilerDelayStart;

    @Shadow @Nullable private MinecraftServer.TimeProfiler debugCommandProfiler;

    @Shadow @Nullable private ServerStatus.Favicon statusIcon;

    private volatile boolean forceTicks;
    private boolean hasStopped = false;
    @Unique private volatile boolean luminara$hasFullyShutdown;

    @Unique private transient ServerLevel arclight$capturedLevel;

    public MinecraftServerMixin(String name) {
        super(name);
    }

    @Unique
    private static CrashReport arclight$constructOrExtractCrashReport(Throwable throwable) {
        ReportedException reportedException = null;
        for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
            if (cause instanceof ReportedException) {
                reportedException = (ReportedException) cause;
            }
        }

        if (reportedException == null) {
            return new CrashReport("Exception in server tick loop", throwable);
        }

        CrashReport report = reportedException.getReport();
        if (reportedException != throwable) {
            report.addCategory("Wrapped in").setDetailError("Wrapping exception", throwable);
        }
        return report;
    }

    private static double calcTps(double avg, double exp, double tps) {
        return (avg * exp) + (tps * (1 - exp));
    }

    private static MinecraftServer getServer() {
        return Bukkit.getServer() instanceof CraftServer
                ? ((CraftServer) Bukkit.getServer()).getServer()
                : null;
    }

    @Shadow
    protected abstract boolean initServer() throws IOException;

    @Shadow
    public abstract void tickServer(BooleanSupplier hasTimeLeft);

    @Shadow
    protected abstract boolean haveTime();

    @Shadow
    protected abstract void waitUntilNextTick();

    @Shadow
    protected abstract void onServerCrash(CrashReport report);

    // @formatter:on

    @Shadow
    public abstract File getServerDirectory();

    @Shadow
    public abstract void halt(boolean wait);

    @Shadow
    public abstract void stopServer();

    @Shadow
    public abstract void onServerExit();

    @Shadow
    public abstract Commands getCommands();

    @Shadow
    protected abstract void updateMobSpawningFlags();

    @Shadow
    public abstract ServerLevel overworld();

    @Shadow
    protected abstract void setupDebugLevel(WorldData p_240778_1_);

    public void arclight$markWorldsDirty() {
        // Fabric has no Forge world-dirty hook; the vanilla save path covers both loaders.
    }

    @Shadow
    public abstract boolean isSpawningMonsters();

    @Shadow
    public abstract boolean isSpawningAnimals();

    @Shadow
    protected abstract void startMetricsRecordingTick();

    @Shadow
    protected abstract void endMetricsRecordingTick();

    @Shadow
    public abstract SystemReport fillSystemReport(SystemReport p_177936_);

    @Shadow
    public abstract boolean isDedicatedServer();

    @Shadow
    public abstract int getFunctionCompilationLevel();

    @Shadow
    public abstract RegistryAccess.Frozen registryAccess();

    @Shadow
    public abstract PlayerList getPlayerList();

    @Shadow
    public abstract boolean enforceSecureProfile();

    @Shadow
    public abstract LayeredRegistryAccess<RegistryLayer> registries();

    @Shadow
    protected abstract ServerStatus buildServerStatus();

    @Shadow
    protected abstract Optional<ServerStatus.Favicon> loadStatusIcon();

    @Override
    public void bridge$safeShutdown(boolean wait, boolean restart) {
        // Restart orchestration is outside the host server loop; either intent stops it the same
        // way.
        this.halt(wait && !this.isSameThread());
    }

    public boolean hasStopped() {
        synchronized (stopLock) {
            return hasStopped;
        }
    }

    @Override
    public boolean bridge$hasStopped() {
        return this.hasStopped();
    }

    @Override
    public boolean bridge$hasFullyShutdown() {
        return this.luminara$hasFullyShutdown;
    }

    @Override
    public void bridge$setForceTicks(boolean forceTicks) {
        this.forceTicks = forceTicks;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    public void arclight$loadOptions(
            Thread p_236723_,
            LevelStorageSource.LevelStorageAccess p_236724_,
            PackRepository p_236725_,
            WorldStem worldStem,
            Proxy p_236727_,
            DataFixer p_236728_,
            Services p_236729_,
            ChunkProgressListenerFactory p_236730_,
            CallbackInfo ci) {
        options = PaperPluginLifecycle.options();
        this.vanillaCommandDispatcher = worldStem.dataPackResources().getCommands();
        this.worldLoader = ArclightCaptures.getDataLoadContext();
        ArclightServer.setMinecraftServer((MinecraftServer) (Object) this);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    protected void runServer() {
        try {
            ARCLIGHT_LOGGER.info("server.starting");
            if (!this.initServer()) {
                throw new IllegalStateException("Failed to initialize server");
            }
            PlatformHooks.handleServerStarted((MinecraftServer) (Object) this);
            if (this.isDedicatedServer()) {
                UpdateChecker.checkOnStartup(PlatformHooks.isForgePresent() ? "forge" : "fabric");
            }
            long endTime = Util.getMillis();
            this.nextTickTime = endTime;
            this.statusIcon = this.loadStatusIcon().orElse(null);
            this.status = this.buildServerStatus();

            Arrays.fill(recentTps, 20);
            long curTime, tickSection = Util.getMillis(), tickCount = 1;

            while (this.running) {
                long i = (curTime = Util.getMillis()) - this.nextTickTime;
                if (i > 2000L && this.nextTickTime - this.lastOverloadWarning >= 15000L) {
                    long j = i / 50L;

                    if (server.getWarnOnOverload()) {
                        ARCLIGHT_LOGGER.warn("server.overload-warning", i, j);
                    }

                    this.nextTickTime += j * 50L;
                    this.lastOverloadWarning = this.nextTickTime;
                }

                if (tickCount++ % SAMPLE_INTERVAL == 0) {
                    double currentTps = (1E3 / (curTime - tickSection)) * SAMPLE_INTERVAL;
                    recentTps[0] = calcTps(recentTps[0], 0.92, currentTps); // 1/exp(5sec/1min)
                    recentTps[1] = calcTps(recentTps[1], 0.9835, currentTps); // 1/exp(5sec/5min)
                    recentTps[2] = calcTps(recentTps[2], 0.9945, currentTps); // 1/exp(5sec/15min)
                    tickSection = curTime;
                }

                if (this.debugCommandProfilerDelayStart) {
                    this.debugCommandProfilerDelayStart = false;
                    this.debugCommandProfiler =
                            new MinecraftServer.TimeProfiler(Util.getNanos(), this.tickCount);
                }

                this.nextTickTime += 50L;
                this.startMetricsRecordingTick();
                this.profiler.push("tick");
                this.tickServer(this::haveTime);
                this.profiler.popPush("nextTickWait");
                this.mayHaveDelayedTasks = true;
                this.delayedTasksMaxNextTickTime =
                        Math.max(Util.getMillis() + 50L, this.nextTickTime);
                this.waitUntilNextTick();
                this.profiler.pop();
                this.endMetricsRecordingTick();
                this.isReady = true;
                JvmProfiler.INSTANCE.onServerTick(this.averageTickTime);
            }
            ARCLIGHT_LOGGER.info("server.stopping");
            PlatformHooks.handleServerStopping((MinecraftServer) (Object) this);
            PlatformHooks
                    .expectServerStopped(); // has to come before finalTick to avoid race conditions
        } catch (Throwable throwable1) {
            ARCLIGHT_LOGGER.error("server.unexpected-exception", throwable1);
            CrashReport crashreport = arclight$constructOrExtractCrashReport(throwable1);
            this.fillSystemReport(crashreport.getSystemReport());

            // Use the new crash handler to determine if we should continue
            boolean shouldContinue =
                    org.craftamethyst.luminara.common.mod.util.ArclightCrashHandler.handleCrash(
                            throwable1, crashreport, this.getServerDirectory());

            if (!shouldContinue) {
                // Original behavior - stop the server
                File file1 =
                        new File(
                                new File(this.getServerDirectory(), "crash-reports"),
                                "crash-" + Util.getFilenameFormattedDateTime() + "-server.txt");
                if (crashreport.saveToFile(file1)) {
                    ARCLIGHT_LOGGER.error("server.crash-report-saved", file1.getAbsolutePath());
                } else {
                    ARCLIGHT_LOGGER.error("server.crash-report-failed");
                }
                this.onServerCrash(crashreport);
            } else {
                // Continue running - log but don't crash
                ARCLIGHT_LOGGER.warn("server.continuing-after-crash");
            }

            PlatformHooks.expectServerStopped(); // Forge: Has to come before
            // MinecraftServer#onServerCrash to avoid race conditions
            this.onServerCrash(crashreport);
        } finally {
            try {
                this.stopped = true;
                this.stopServer();
            } catch (Throwable throwable) {
                ARCLIGHT_LOGGER.error("server.stop-exception", throwable);
            } finally {
                if (this.services.profileCache() != null) {
                    this.services.profileCache().clearExecutor();
                }
                WatchdogThread.doStop();
                PlatformHooks.handleServerStopped((MinecraftServer) (Object) this);
                ARCLIGHT_LOGGER.info("server.stopped");
                ServerShutdownWatchdog.start();
                this.onServerExit();
                this.luminara$hasFullyShutdown = true;
            }
        }
    }

    @Inject(method = "stopServer", cancellable = true, at = @At("HEAD"))
    public void arclight$setStopped(CallbackInfo ci) {
        ArclightServer.shutdownChatExecutor();
        synchronized (stopLock) {
            if (hasStopped) {
                ci.cancel();
                return;
            }
            hasStopped = true;
        }
    }

    @Inject(
            method = "stopServer",
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            ordinal = 0,
                            shift = At.Shift.AFTER,
                            target = "Lorg/slf4j/Logger;info(Ljava/lang/String;)V"))
    public void arclight$unloadPlugins(CallbackInfo ci) {
        if (this.server != null) {
            this.server.disablePlugins();
        }
        MetricsManager.shutdown();
    }

    @Inject(method = "createLevels", at = @At("RETURN"))
    public void arclight$enablePlugins(ChunkProgressListener p_240787_1_, CallbackInfo ci) {
        ((CraftServerBridge) (Object) this.server).bridge$reloadPaperWorldConfigurations();
        BukkitRegistry.unlockRegistries();
        try {
            this.server.enablePlugins(PluginLoadOrder.POSTWORLD);
        } finally {
            BukkitRegistry.lockRegistries();
        }
        try {
            MetricsManager.initialize(
                    ArclightVersion.current().getReleaseName(), this.getServerDirectory(), this);
        } catch (Exception e) {
            ARCLIGHT_LOGGER.error("Failed to initialize metrics", e);
        }
    }

    private void executeModerately() {
        this.runAllTasks();
        this.bridge$drainQueuedTasks();
        java.util.concurrent.locks.LockSupport.parkNanos("executing tasks", 1000L);
    }

    @Override
    public void bridge$drainQueuedTasks() {
        while (!processQueue.isEmpty()) {
            processQueue.remove().run();
        }
    }

    @Inject(method = "haveTime", cancellable = true, at = @At("HEAD"))
    private void arclight$forceAheadOfTime(CallbackInfoReturnable<Boolean> cir) {
        if (this.forceTicks) cir.setReturnValue(true);
    }

    @Inject(
            method = "createLevels",
            at = @At(value = "NEW", ordinal = 0, target = "net/minecraft/server/level/ServerLevel"))
    private void arclight$registerEnv(ChunkProgressListener p_240787_1_, CallbackInfo ci) {
        BukkitRegistry.registerEnvironments(
                this.registryAccess().registryOrThrow(Registries.LEVEL_STEM));
    }

    @ModifyArg(
            method = "createLevels",
            index = 1,
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            target =
                                    "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object arclight$worldInitCapture(Object value) {
        arclight$capturedLevel = (ServerLevel) value;
        return value;
    }

    @Inject(
            method = "createLevels",
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            target =
                                    "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private void arclight$worldInit(ChunkProgressListener chunkProgressListener, CallbackInfo ci) {
        ServerLevel serverWorld = arclight$capturedLevel;
        arclight$capturedLevel = null;
        if (serverWorld != null) {
            this.levels.put(serverWorld.dimension(), serverWorld);

            if (((CraftServer) Bukkit.getServer()).scoreboardManager == null) {
                ((CraftServer) Bukkit.getServer()).scoreboardManager =
                        new CraftScoreboardManager(
                                (MinecraftServer) (Object) this, serverWorld.getScoreboard());
            }
            if (((WorldBridge) serverWorld).bridge$getGenerator() != null) {
                ((WorldBridge) serverWorld)
                        .bridge$getWorld()
                        .getPopulators()
                        .addAll(
                                ((WorldBridge) serverWorld)
                                        .bridge$getGenerator()
                                        .getDefaultPopulators(
                                                ((WorldBridge) serverWorld).bridge$getWorld()));
            }
            Bukkit.getPluginManager()
                    .callEvent(new WorldInitEvent(((WorldBridge) serverWorld).bridge$getWorld()));
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void prepareLevels(ChunkProgressListener listener) {
        ServerLevel serverworld = this.overworld();
        this.forceTicks = true;
        ARCLIGHT_LOGGER.info("world.loading", serverworld.dimension().location());
        ARCLIGHT_LOGGER.info("server.preparing-start-region", serverworld.dimension().location());
        BlockPos blockpos = serverworld.getSharedSpawnPos();
        listener.updateSpawnPos(new ChunkPos(blockpos));
        ServerChunkCache serverchunkprovider = serverworld.getChunkSource();
        this.nextTickTime = Util.getMillis();

        serverchunkprovider.addRegionTicket(
                TicketType.START, new ChunkPos(blockpos), 11, Unit.INSTANCE);
        while (serverchunkprovider.getTickingGenerated() < 441) {
            this.executeModerately();
        }

        this.executeModerately();

        for (ServerLevel serverWorld : this.levels.values()) {
            if (((WorldBridge) serverWorld).bridge$getWorld().getKeepSpawnInMemory()) {
                ForcedChunksSavedData forcedchunkssavedata =
                        serverWorld.getDataStorage().get(ForcedChunksSavedData::load, "chunks");
                if (forcedchunkssavedata != null) {
                    LongIterator longiterator = forcedchunkssavedata.getChunks().iterator();

                    while (longiterator.hasNext()) {
                        long i = longiterator.nextLong();
                        ChunkPos chunkpos = new ChunkPos(i);
                        serverWorld.getChunkSource().updateChunkForced(chunkpos, true);
                    }
                    PlatformHooks.reinstatePersistentChunks(serverWorld, forcedchunkssavedata);
                }
            }
            Bukkit.getPluginManager()
                    .callEvent(new WorldLoadEvent(((WorldBridge) serverWorld).bridge$getWorld()));
            ARCLIGHT_LOGGER.info(
                    "world.loaded", ((WorldBridge) serverWorld).bridge$getWorld().getName());
        }

        this.executeModerately();
        listener.stop();
        this.updateMobSpawningFlags();
        this.forceTicks = false;
    }

    // bukkit methods
    public void initWorld(
            ServerLevel serverWorld,
            ServerLevelData worldInfo,
            WorldData saveData,
            WorldOptions worldOptions) {
        ARCLIGHT_LOGGER.info(
                "world.creating", ((WorldBridge) serverWorld).bridge$getWorld().getName());

        boolean flag = saveData.isDebugWorld();
        if (((WorldBridge) serverWorld).bridge$getGenerator() != null) {
            ((WorldBridge) serverWorld)
                    .bridge$getWorld()
                    .getPopulators()
                    .addAll(
                            ((WorldBridge) serverWorld)
                                    .bridge$getGenerator()
                                    .getDefaultPopulators(
                                            ((WorldBridge) serverWorld).bridge$getWorld()));
        }

        WorldBorder worldborder = serverWorld.getWorldBorder();
        worldborder.applySettings(worldInfo.getWorldBorder());

        if (!worldInfo.isInitialized()) {
            try {
                worldInfo.setInitialized(true);
                if (flag) {
                    this.setupDebugLevel(this.worldData);
                }
            } catch (Throwable throwable) {
                CrashReport crashreport =
                        CrashReport.forThrowable(throwable, "Exception initializing level");
                try {
                    serverWorld.fillReportDetails(crashreport);
                } catch (Throwable throwable2) {
                    // empty catch block
                }
                throw new ReportedException(crashreport);
            }
            worldInfo.setInitialized(true);
        }

        ARCLIGHT_LOGGER.info(
                "world.created", ((WorldBridge) serverWorld).bridge$getWorld().getName());
    }

    // bukkit methods
    public void prepareLevels(ChunkProgressListener listener, ServerLevel serverWorld) {
        this.arclight$markWorldsDirty();
        PlatformHooks.postLevelLoad(serverWorld);
        if (!((WorldBridge) serverWorld).bridge$getWorld().getKeepSpawnInMemory()) {
            return;
        }
        this.forceTicks = true;
        ARCLIGHT_LOGGER.info("server.preparing-start-region", serverWorld.dimension().location());
        BlockPos blockpos = serverWorld.getSharedSpawnPos();
        listener.updateSpawnPos(new ChunkPos(blockpos));
        ServerChunkCache serverchunkprovider = serverWorld.getChunkSource();
        this.nextTickTime = Util.getMillis();
        serverchunkprovider.addRegionTicket(
                TicketType.START, new ChunkPos(blockpos), 11, Unit.INSTANCE);

        while (serverchunkprovider.getTickingGenerated() < 441) {
            this.executeModerately();
        }

        this.executeModerately();

        ForcedChunksSavedData forcedchunkssavedata =
                serverWorld.getDataStorage().get(ForcedChunksSavedData::load, "chunks");
        if (forcedchunkssavedata != null) {
            LongIterator longiterator = forcedchunkssavedata.getChunks().iterator();

            while (longiterator.hasNext()) {
                long i = longiterator.nextLong();
                ChunkPos chunkpos = new ChunkPos(i);
                serverWorld.getChunkSource().updateChunkForced(chunkpos, true);
            }
            PlatformHooks.reinstatePersistentChunks(serverWorld, forcedchunkssavedata);
        }
        this.executeModerately();
        listener.stop();
        // this.updateMobSpawningFlags();
        serverWorld.setSpawnSettings(this.isSpawningMonsters(), this.isSpawningAnimals());
        this.forceTicks = false;
    }

    // bukkit callbacks
    public void addLevel(ServerLevel level) {
        this.levels.put(level.dimension(), level);
        ((CraftServerBridge) (Object) this.server).bridge$reloadPaperWorldConfigurations();
        org.craftamethyst.luminara.common.mod.server.PaperChunkAccess.loadWorld(level);
        this.arclight$markWorldsDirty();
    }

    public void removeLevel(ServerLevel level) {
        org.craftamethyst.luminara.common.mod.server.PaperChunkAccess.unload(level);
        PlatformHooks.postLevelUnload(level);
        this.levels.remove(level.dimension());
        this.arclight$markWorldsDirty();
    }

    @Override
    public WorldLoader.DataLoadContext bridge$getWorldLoader() {
        return this.worldLoader;
    }

    @Override
    public void bridge$addLevel(ServerLevel level) {
        this.addLevel(level);
    }

    @Override
    public void bridge$removeLevel(ServerLevel level) {
        this.removeLevel(level);
    }

    @Override
    public void bridge$initWorld(
            ServerLevel level,
            ServerLevelData levelData,
            WorldData worldData,
            WorldOptions options) {
        this.initWorld(level, levelData, worldData, options);
    }

    @Override
    public void bridge$prepareLevels(ChunkProgressListener listener, ServerLevel level) {
        this.prepareLevels(listener, level);
    }

    @Override
    public ConsoleCommandSender bridge$getConsole() {
        return this.console;
    }

    @Inject(method = "tickChildren", at = @At("HEAD"))
    public void arclight$runScheduler(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ArclightConstants.currentTick = this.tickCount;
        this.server.getScheduler().mainThreadHeartbeat(this.tickCount);
        this.bridge$drainQueuedTasks();
        org.craftamethyst.luminara.common.mod.server.PaperChunkAccess.tick();
        org.craftamethyst.luminara.common.mod.server.PaperSchedulerHooks
                .tickGlobalRegionScheduler();
    }

    @Inject(
            method = "desc=/V$/",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/packs/repository/PackRepository;setSelected(Ljava/util/Collection;)V"))
    private void arclight$syncCommand(CallbackInfo ci) {
        this.server.syncCommands();
    }

    @Override
    public void bridge$setAutosavePeriod(int autosavePeriod) {
        this.autosavePeriod = autosavePeriod;
    }

    @Override
    public int bridge$getAutosavePeriod() {
        return this.autosavePeriod;
    }

    @Override
    public void bridge$setConsole(ConsoleCommandSender console) {
        this.console = console;
    }

    @Override
    public void bridge$setServer(CraftServer server) {
        this.server = server;
    }

    @Override
    public RemoteConsoleCommandSender bridge$getRemoteConsole() {
        return remoteConsole;
    }

    @Override
    public void bridge$setRemoteConsole(RemoteConsoleCommandSender sender) {
        this.remoteConsole = sender;
    }

    @Override
    public void bridge$queuedProcess(Runnable runnable) {
        processQueue.add(runnable);
    }

    public CommandSender getBukkitSender(CommandSourceStack wrapper) {
        return console;
    }

    @Override
    public CommandSender bridge$getBukkitSender(CommandSourceStack wrapper) {
        return getBukkitSender(wrapper);
    }

    @Override
    public Commands bridge$getVanillaCommands() {
        return this.vanillaCommandDispatcher;
    }

    public boolean isDebugging() {
        return false;
    }

    @Override
    public boolean bridge$isDebugging() {
        return LOGGER.isDebugEnabled();
    }

    @Override
    public void bridge$dumpTraceForThread(String reason) {
        LOGGER.debug(reason, new Throwable(reason));
    }

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void arclight$enableWatchdogWarnings(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        WatchdogThread.hasStarted = true;
    }
}
