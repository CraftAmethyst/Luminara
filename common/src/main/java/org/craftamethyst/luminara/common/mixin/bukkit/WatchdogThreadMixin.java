package org.craftamethyst.luminara.common.mixin.bukkit;

import com.mojang.logging.LogUtils;

import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.ServerWatchdog;

import org.spigotmc.WatchdogThread;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.TimeUnit;

@Mixin(ServerWatchdog.class)
public class WatchdogThreadMixin {
    @Shadow @Final private DedicatedServer server;
    @Unique private long arclight$lastEarlyWarning;

    @Redirect(
            method = "run",
            at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", remap = false))
    private void arclight$pollEarlyWarnings(long delay) throws InterruptedException {
        if (delay <= 1000L || !WatchdogThread.earlyWarningsEnabled()) {
            Thread.sleep(delay);
            return;
        }
        final long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(delay);
        long remaining = delay;
        do {
            Thread.sleep(Math.min(remaining, 1000L));
            remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
            if (remaining <= 0L || !this.server.isRunning()) return;
            try {
                this.arclight$lastEarlyWarning =
                        WatchdogThread.earlyWarning(this.server, this.arclight$lastEarlyWarning);
            } catch (RuntimeException exception) {
                LogUtils.getLogger()
                        .warn("Unable to collect early watchdog diagnostics", exception);
            }
            remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
        } while (remaining > 0L);
    }

    @Inject(
            method = "run",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/lang/management/ManagementFactory;getThreadMXBean()Ljava/lang/management/ThreadMXBean;",
                            remap = false))
    private void arclight$dumpLongTimeoutDetails(CallbackInfo ci) {
        try {
            WatchdogThread.longTimeout(this.server);
        } catch (RuntimeException exception) {
            LogUtils.getLogger().warn("Unable to collect watchdog diagnostics", exception);
        }
    }
}
