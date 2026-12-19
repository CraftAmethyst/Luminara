package org.craftamethyst.luminara.common.mixin.bukkit;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import net.minecraft.world.entity.Entity;

import org.craftamethyst.luminara.common.mod.server.PaperEntityTaskTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
        targets =
                "io.papermc.paper.threadedregions.scheduler.FoliaEntityScheduler$EntityScheduledTask",
        remap = false)
public abstract class FoliaEntityScheduledTaskMixin {
    @Inject(method = "accept", at = @At("RETURN"))
    private void luminara$untrackCompletedTask(Entity entity, CallbackInfo ci) {
        ScheduledTask task = (ScheduledTask) (Object) this;
        if (entity.isRemoved() || !task.isRepeatingTask() || !task.getOwningPlugin().isEnabled()) {
            PaperEntityTaskTracker.untrack(task);
        }
    }

    @Inject(method = "cancel", at = @At("RETURN"))
    private void luminara$untrackCancelledTask(CallbackInfoReturnable<?> cir) {
        PaperEntityTaskTracker.untrack((ScheduledTask) (Object) this);
    }
}
