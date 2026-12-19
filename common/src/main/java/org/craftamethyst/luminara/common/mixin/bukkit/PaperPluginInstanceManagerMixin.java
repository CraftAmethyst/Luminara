package org.craftamethyst.luminara.common.mixin.bukkit;

import io.izzel.arclight.api.Unsafe;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

@Mixin(targets = "io.papermc.paper.plugin.manager.PaperPluginInstanceManager", remap = false)
public abstract class PaperPluginInstanceManagerMixin {
    @Unique private static final AtomicInteger luminara$cmiThreadCounter = new AtomicInteger();

    @Inject(
            method = "enablePlugin",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lorg/bukkit/plugin/java/JavaPlugin;setEnabled(Z)V",
                            shift = At.Shift.BEFORE))
    private void luminara$reviveCmiExecutor(Plugin plugin, CallbackInfo ci) {
        if (plugin == null || !"CMI".equalsIgnoreCase(plugin.getName())) {
            return;
        }
        try {
            ClassLoader loader = plugin.getClass().getClassLoader();
            Class<?> threadClass = Class.forName("com.Zrips.CMI.utils.CMIThread", false, loader);
            Field executorField = threadClass.getDeclaredField("EXECUTOR");
            executorField.setAccessible(true);
            ExecutorService executor = (ExecutorService) executorField.get(null);
            if (executor != null && !executor.isShutdown() && !executor.isTerminated()) {
                return;
            }

            int poolSize = Math.max(2, Runtime.getRuntime().availableProcessors() - 1);
            ExecutorService replacement =
                    Executors.newFixedThreadPool(
                            poolSize,
                            runnable -> {
                                Thread thread = new Thread(runnable);
                                thread.setName(
                                        "CMI Thread-"
                                                + luminara$cmiThreadCounter.incrementAndGet());
                                thread.setDaemon(true);
                                return thread;
                            });

            Object base = Unsafe.staticFieldBase(executorField);
            long offset = Unsafe.staticFieldOffset(executorField);
            Unsafe.putObjectVolatile(base, offset, replacement);
            plugin.getLogger()
                    .warning(
                            "[Arclight] Revived terminated CMI async executor to avoid startup"
                                + " failure.");
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable throwable) {
            plugin.getLogger()
                    .log(
                            Level.WARNING,
                            "[Arclight] Failed to revive CMI async executor.",
                            throwable);
        }
    }

    @Inject(method = "disablePlugin", at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void luminara$cancelPaperSchedulerTasks(Plugin plugin, CallbackInfo ci) {
        var server = Bukkit.getServer();
        server.getGlobalRegionScheduler().cancelTasks(plugin);
        server.getAsyncScheduler().cancelTasks(plugin);
        org.craftamethyst.luminara.common.mod.server.PaperEntityTaskTracker.cancelTasks(plugin);
    }
}
