package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.world.entity.Entity;

import org.craftamethyst.luminara.common.bridge.core.entity.InternalEntityBridge;
import org.craftamethyst.luminara.common.mod.server.PaperSchedulerHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityPaperSchedulerMixin {
    @Unique private boolean luminara$paperSchedulerRetired;

    @Inject(method = "tick", at = @At("HEAD"))
    private void luminara$tickPaperEntityScheduler(CallbackInfo ci) {
        PaperSchedulerHooks.tickEntityScheduler((Entity) (Object) this);
    }

    @Inject(method = "setRemoved", at = @At("RETURN"))
    private void luminara$retirePaperEntityScheduler(Entity.RemovalReason reason, CallbackInfo ci) {
        if ((Object) this instanceof net.minecraft.server.level.ServerPlayer
                || reason == Entity.RemovalReason.CHANGED_DIMENSION
                || !reason.shouldDestroy()
                || luminara$paperSchedulerRetired) {
            return;
        }

        luminara$paperSchedulerRetired = true;
        ((InternalEntityBridge) this).internal$getBukkitEntity().taskScheduler.retire();
    }
}
