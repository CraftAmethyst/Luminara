package org.craftamethyst.luminara.common.bridge.core.server;

import net.minecraft.commands.Commands;

import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.craftbukkit.v.CraftServer;

public interface MinecraftServerBridge {
    void bridge$setAutosavePeriod(int autosavePeriod);

    int bridge$getAutosavePeriod();

    void bridge$setConsole(ConsoleCommandSender console);

    void bridge$setServer(CraftServer server);

    RemoteConsoleCommandSender bridge$getRemoteConsole();

    void bridge$setRemoteConsole(RemoteConsoleCommandSender sender);

    void bridge$queuedProcess(Runnable runnable);

    void bridge$drainQueuedTasks();

    void bridge$safeShutdown(boolean wait, boolean restart);

    boolean bridge$hasStopped();

    boolean bridge$hasFullyShutdown();

    void bridge$setForceTicks(boolean forceTicks);

    Commands bridge$getVanillaCommands();

    int bridge$getCurrentTick();

    double[] bridge$getRecentTps();

    long[] bridge$getRecentTickTimes();

    double bridge$getAverageTickTime();

    boolean bridge$isDebugging();

    void bridge$dumpTraceForThread(String reason);

    net.minecraft.server.WorldLoader.DataLoadContext bridge$getWorldLoader();

    ConsoleCommandSender bridge$getConsole();

    void bridge$addLevel(net.minecraft.server.level.ServerLevel level);

    void bridge$removeLevel(net.minecraft.server.level.ServerLevel level);

    void bridge$initWorld(
            net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.level.storage.ServerLevelData levelData,
            net.minecraft.world.level.storage.WorldData worldData,
            net.minecraft.world.level.levelgen.WorldOptions options);

    void bridge$prepareLevels(
            net.minecraft.server.level.progress.ChunkProgressListener listener,
            net.minecraft.server.level.ServerLevel level);
}
