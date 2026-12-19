package org.craftamethyst.luminara.common.mixin.core.server.level;

import net.minecraft.world.entity.Entity;

import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net/minecraft/server/level/ServerLevel$EntityCallbacks")
public abstract class ServerLevel_EntityCallbacksMixin_Fabric {

    @Inject(method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
    private void arclight$valid(Entity entity, CallbackInfo ci) {
        ((EntityBridge) entity).bridge$setValid(true);
    }

    @Inject(method = "onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
    private void arclight$invalid(Entity entity, CallbackInfo ci) {
        ((EntityBridge) entity).bridge$setValid(false);
    }

    @Inject(method = "onSectionChange(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void arclight$sectionStatusStart(Entity entity, CallbackInfo ci) {
        ((EntityBridge) entity).bridge$setUpdatingSectionStatus(true);
    }

    @Inject(method = "onSectionChange(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
    private void arclight$sectionStatusEnd(Entity entity, CallbackInfo ci) {
        ((EntityBridge) entity).bridge$setUpdatingSectionStatus(false);
    }
}
