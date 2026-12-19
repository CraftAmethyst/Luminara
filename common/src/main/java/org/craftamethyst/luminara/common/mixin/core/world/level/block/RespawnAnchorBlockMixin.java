package org.craftamethyst.luminara.common.mixin.core.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.bukkit.craftbukkit.v.block.CraftBlockStates;
import org.bukkit.event.player.PlayerSpawnChangeEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.util.DamageSourceBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RespawnAnchorBlock.class)
public class RespawnAnchorBlockMixin {
    @org.spongepowered.asm.mixin.Unique
    private static final ThreadLocal<org.bukkit.block.BlockState> arclight$explodedBlockState =
            new ThreadLocal<>();

    @Inject(method = "explode", at = @At("HEAD"))
    private void arclight$captureExplodedBlockState(
            BlockState state,
            Level level,
            BlockPos pos,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        arclight$explodedBlockState.set(CraftBlockStates.getUnplacedBlockState(level, pos, state));
    }

    @Inject(method = "explode", at = @At("RETURN"))
    private void arclight$clearExplodedBlockState(
            BlockState state,
            Level level,
            BlockPos pos,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        arclight$explodedBlockState.remove();
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
            method = "explode",
            at =
                    @org.spongepowered.asm.mixin.injection.At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/damagesource/DamageSources;badRespawnPointExplosion(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource arclight$attachExplodedBlockState(DamageSources sources, Vec3 position) {
        DamageSource source = sources.badRespawnPointExplosion(position);
        ((DamageSourceBridge) source)
                .bridge$setExplodedBlockState(arclight$explodedBlockState.get());
        return source;
    }

    @Inject(
            method = "use",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V"))
    private void arclight$cause(
            BlockState p_55874_,
            Level p_55875_,
            BlockPos p_55876_,
            Player player,
            InteractionHand p_55878_,
            BlockHitResult p_55879_,
            CallbackInfoReturnable<InteractionResult> cir) {
        ((ServerPlayerEntityBridge) player)
                .bridge$pushChangeSpawnCause(PlayerSpawnChangeEvent.Cause.RESPAWN_ANCHOR);
    }
}
