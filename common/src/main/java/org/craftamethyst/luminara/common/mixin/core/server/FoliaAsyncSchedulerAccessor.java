package org.craftamethyst.luminara.common.mixin.core.server;

import io.papermc.paper.threadedregions.scheduler.FoliaAsyncScheduler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.ScheduledExecutorService;

@Mixin(value = FoliaAsyncScheduler.class, remap = false)
public interface FoliaAsyncSchedulerAccessor {
    @Accessor("executors")
    java.util.concurrent.Executor luminara$getExecutors();

    @Accessor("timerThread")
    ScheduledExecutorService luminara$getTimerThread();
}
