package org.craftamethyst.luminara.common.mixin.bukkit;

import io.papermc.paper.threadedregions.scheduler.FoliaEntityScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import org.craftamethyst.luminara.common.mod.server.PaperEntityTaskTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FoliaEntityScheduler.class, remap = false)
public abstract class FoliaEntitySchedulerMixin {
    @Inject(method = "scheduleInternal", at = @At("HEAD"))
    private void luminara$trackTask(
            @Coerce ScheduledTask task, long delay, CallbackInfoReturnable<Boolean> cir) {
        PaperEntityTaskTracker.track(task);
    }

    @Inject(method = "scheduleInternal", at = @At("RETURN"))
    private void luminara$untrackRejectedTask(
            @Coerce ScheduledTask task, long delay, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) PaperEntityTaskTracker.untrack(task);
    }
}
