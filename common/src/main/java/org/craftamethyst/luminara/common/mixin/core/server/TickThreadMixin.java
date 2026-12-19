package org.craftamethyst.luminara.common.mixin.core.server;

import io.papermc.paper.util.TickThread;

import net.minecraft.server.MinecraftServer;

import org.craftamethyst.luminara.common.mod.server.ArclightServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TickThread.class, remap = false)
public abstract class TickThreadMixin {

    @Inject(method = "isTickThread", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arclight$isTickThread(CallbackInfoReturnable<Boolean> cir) {
        if (Thread.currentThread() instanceof TickThread) {
            cir.setReturnValue(true);
            return;
        }
        MinecraftServer server = ArclightServer.getMinecraftServer();
        cir.setReturnValue(server != null && Thread.currentThread() == server.getRunningThread());
    }
}
