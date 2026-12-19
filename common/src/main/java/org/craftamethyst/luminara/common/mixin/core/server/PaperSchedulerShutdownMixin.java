package org.craftamethyst.luminara.common.mixin.core.server;

import net.minecraft.server.MinecraftServer;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.CraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class PaperSchedulerShutdownMixin {
    @Inject(method = "stopServer", at = @At("RETURN"))
    private void luminara$shutdownPaperAsyncScheduler(CallbackInfo ci) {
        if (Bukkit.getServer() instanceof CraftServer server) {
            io.papermc.paper.threadedregions.scheduler.FoliaAsyncScheduler scheduler =
                    (io.papermc.paper.threadedregions.scheduler.FoliaAsyncScheduler)
                            server.getAsyncScheduler();
            FoliaAsyncSchedulerAccessor accessor = (FoliaAsyncSchedulerAccessor) (Object) scheduler;
            accessor.luminara$getTimerThread().shutdownNow();
            ((java.util.concurrent.ExecutorService) accessor.luminara$getExecutors()).shutdownNow();
        }
    }
}
