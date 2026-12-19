package org.craftamethyst.luminara.common.mixin.core.world.entity.animal.allay;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;

import org.bukkit.event.entity.CreatureSpawnEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.PaperAllayBridge;
import org.craftamethyst.luminara.common.bridge.core.world.WorldBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Allay.class)
public abstract class PaperAllayMixin implements PaperAllayBridge {
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_CAN_DUPLICATE;
    @Unique private boolean luminara$forceDancing;
    @Unique private boolean luminara$duplicated;

    @Override
    public void bridge$setCanDuplicate(boolean canDuplicate) {
        ((Allay) (Object) this).getEntityData().set(DATA_CAN_DUPLICATE, canDuplicate);
    }

    @Override
    public void bridge$setForceDancing(boolean forceDancing) {
        this.luminara$forceDancing = forceDancing;
    }

    @Inject(method = "shouldStopDancing", at = @At("HEAD"), cancellable = true)
    private void luminara$keepDancing(CallbackInfoReturnable<Boolean> cir) {
        if (this.luminara$forceDancing) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public Allay bridge$duplicateAllay() {
        Allay source = (Allay) (Object) this;
        Allay duplicate = EntityType.ALLAY.create(source.level());
        if (duplicate != null) {
            duplicate.moveTo(source.position());
            duplicate.setPersistenceRequired();
            duplicate.resetDuplicationCooldown();
            source.resetDuplicationCooldown();
            ((WorldBridge) source.level())
                    .bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason.DUPLICATION);
            if (!source.level().addFreshEntity(duplicate)) {
                return null;
            }
        }
        return duplicate;
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
            method = "mobInteract",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/animal/allay/Allay;duplicateAllay()V"))
    private void luminara$duplicateWithReason(Allay source) {
        this.luminara$duplicated = this.bridge$duplicateAllay() != null;
    }

    @Inject(
            method = "mobInteract",
            at =
                    @At(
                            value = "INVOKE",
                            shift = At.Shift.AFTER,
                            target =
                                    "Lnet/minecraft/world/entity/animal/allay/Allay;duplicateAllay()V"),
            cancellable = true)
    private void luminara$handleCancelledDuplication(
            Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!this.luminara$duplicated) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
