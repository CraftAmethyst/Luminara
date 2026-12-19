package org.craftamethyst.luminara.common.mixin.core.world.spawner;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.PhantomSpawner;

import org.bukkit.event.entity.CreatureSpawnEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.PaperSpawningEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(PhantomSpawner.class)
public class PhantomSpawnerMixin {
    @Unique private UUID luminara$spawningPlayer;

    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0)
    private ServerPlayer luminara$rememberSpawner(ServerPlayer player) {
        this.luminara$spawningPlayer = player.getUUID();
        return player;
    }

    @Redirect(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void luminara$spawnPhantom(ServerLevel level, Entity phantom) {
        ((PaperSpawningEntityBridge) phantom)
                .bridge$setSpawningEntity(this.luminara$spawningPlayer);
        ((WorldBridge) level).bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason.NATURAL);
        level.addFreshEntityWithPassengers(phantom);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void luminara$forgetSpawner(CallbackInfoReturnable<Integer> cir) {
        this.luminara$spawningPlayer = null;
    }
}
