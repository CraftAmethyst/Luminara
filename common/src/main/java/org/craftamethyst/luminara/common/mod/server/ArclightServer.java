package org.craftamethyst.luminara.common.mod.server;

import com.google.common.util.concurrent.ThreadFactoryBuilder;

import io.izzel.arclight.api.Arclight;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.dimension.LevelStem;

import org.bukkit.World;
import org.bukkit.craftbukkit.v.CraftServer;
import org.craftamethyst.luminara.common.bridge.bukkit.CraftServerBridge;
import org.craftamethyst.luminara.common.bridge.core.server.MinecraftServerBridge;
import org.craftamethyst.luminara.common.mod.ArclightCommon;
import org.craftamethyst.luminara.common.mod.util.log.LuminaraLog;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;

public class ArclightServer {

    private static final ExecutorWithThread mainThreadExecutor =
            new ExecutorWithThread() {
                @Override
                public void execute(@NotNull Runnable command) {
                    executeOnMainThread(command);
                }

                @Override
                public Thread get() {
                    return getMinecraftServer().getRunningThread();
                }
            };
    private static final ExecutorService chatExecutor =
            Executors.newCachedThreadPool(
                    new ThreadFactoryBuilder()
                            .setDaemon(true)
                            .setNameFormat("Async Chat Thread - #%d")
                            .setThreadFactory(chatFactory())
                            .build());
    private static CraftServer server;
    private static volatile MinecraftServer minecraftServer;

    public static void setMinecraftServer(MinecraftServer server) {
        minecraftServer = server;
    }

    private static ThreadFactory chatFactory() {
        var group = Thread.currentThread().getThreadGroup();
        var classLoader = Thread.currentThread().getContextClassLoader();
        return r -> {
            var thread = new Thread(group, r);
            thread.setContextClassLoader(classLoader);
            return thread;
        };
    }

    @SuppressWarnings("ConstantConditions")
    public static CraftServer createOrLoad(DedicatedServer console, PlayerList playerList) {
        if (server == null) {
            Arclight.setServer(ArclightCommon.api().createArclightServer());
            setMinecraftServer(console);
            try {
                server = new CraftServer(console, playerList);
                ((MinecraftServerBridge) console).bridge$setServer(server);
                ((MinecraftServerBridge) console)
                        .bridge$setConsole(new ArclightConsoleCommandSender());

                Class.forName("org.sqlite.JDBC");
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (Throwable t) {
                throw new RuntimeException("Error initializing Arclight", t);
            }
            try {
                LuminaraLog.LOGGER.info("registry.begin");
                BukkitRegistry.registerAll(console);
                org.spigotmc.SpigotConfig.init(new File("./spigot.yml"));
                org.spigotmc.SpigotConfig.registerCommands();
            } catch (Throwable t) {
                LuminaraLog.LOGGER.error("registry.error", t);
                throw t;
            }
        } else {
            ((CraftServerBridge) (Object) server).bridge$setPlayerList(playerList);
        }
        return server;
    }

    public static CraftServer get() {
        return Objects.requireNonNull(server);
    }

    public static boolean isPrimaryThread() {
        MinecraftServer current = getMinecraftServer();
        return current != null
                && (server == null
                        ? Thread.currentThread().equals(current.getRunningThread())
                        : server.isPrimaryThread());
    }

    public static MinecraftServer getMinecraftServer() {
        MinecraftServer current = minecraftServer;
        return current != null ? current : ArclightCommon.api().getCurrentServer();
    }

    public static void executeOnMainThread(Runnable runnable) {
        ((MinecraftServerBridge) getMinecraftServer()).bridge$queuedProcess(runnable);
        if (LockSupport.getBlocker(getMinecraftServer().getRunningThread())
                == "waiting for tasks") {
            LockSupport.unpark(getMinecraftServer().getRunningThread());
        }
    }

    public static Executor getMainThreadExecutor() {
        return mainThreadExecutor;
    }

    public static ExecutorService getChatExecutor() {
        return chatExecutor;
    }

    public static void shutdownChatExecutor() {
        chatExecutor.shutdownNow();
    }

    public static World.Environment getEnvironment(ResourceKey<LevelStem> key) {
        return BukkitRegistry.DIM_MAP.getOrDefault(key, World.Environment.CUSTOM);
    }

    private interface ExecutorWithThread extends Executor, Supplier<Thread> {}
}
