package org.craftamethyst.luminara.common.mixin.core.commands;

import com.destroystokyo.paper.brigadier.BukkitBrigadierCommandSource;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.tree.CommandNode;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.command.VanillaCommandWrapper;
import org.craftamethyst.luminara.common.bridge.core.command.CommandSourceBridge;
import org.craftamethyst.luminara.common.bridge.core.command.ICommandSourceBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge;
import org.craftamethyst.luminara.common.mod.command.ArclightDummyCommandSender;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;

@Mixin(CommandSourceStack.class)
public abstract class CommandSourceStackMixin
        implements CommandSourceBridge, BukkitBrigadierCommandSource {

    // @formatter:off
    @Shadow @Final @Mutable public CommandSource source;

    public CommandNode currentCommand;

    private boolean bypassSelectorPermissions;

    @Shadow @Final private int permissionLevel;

    // @formatter:on

    @Shadow
    public abstract ServerLevel getLevel();

    @Override
    public void bridge$setSource(CommandSource source) {
        this.source = source;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "hasPermission", cancellable = true, at = @At("HEAD"))
    public void arclight$checkPermission(int level, CallbackInfoReturnable<Boolean> cir) {
        CommandNode currentCommand = bridge$getCurrentCommand();
        if (currentCommand != null) {
            cir.setReturnValue(
                    hasPermission(level, VanillaCommandWrapper.getPermission(currentCommand)));
        }
    }

    @Redirect(
            method = "broadcastToAdmins",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/players/PlayerList;isOp(Lcom/mojang/authlib/GameProfile;)Z"))
    private boolean arclight$feedbackPermission(PlayerList instance, GameProfile profile) {
        return ((EntityBridge) instance.getPlayer(profile.getId()))
                .bridge$getBukkitEntity()
                .hasPermission("minecraft.admin.command_feedback");
    }

    public boolean hasPermission(int i, String bukkitPermission) {
        // World is null when loading functions
        return (((getLevel() == null
                                || !((CraftServer) Bukkit.getServer()).ignoreVanillaPermissions)
                        && this.permissionLevel >= i)
                || getBukkitSender().hasPermission(bukkitPermission));
    }

    @Override
    public boolean bridge$hasPermission(int i, String bukkitPermission) {
        return hasPermission(i, bukkitPermission);
    }

    @Override
    public boolean bridge$getBypassSelectorPermissions() {
        return this.bypassSelectorPermissions;
    }

    @Override
    public void bridge$setBypassSelectorPermissions(boolean bypassSelectorPermissions) {
        this.bypassSelectorPermissions = bypassSelectorPermissions;
    }

    @Override
    public CommandNode<?> bridge$getCurrentCommand() {
        return currentCommand;
    }

    @Override
    public void bridge$setCurrentCommand(CommandNode<?> node) {
        this.currentCommand = node;
    }

    public CommandSender getBukkitSender() {
        var thus = (CommandSourceStack) (Object) this;
        var sender =
                this.source instanceof ICommandSourceBridge bridge
                        ? bridge.bridge$getBukkitSender(thus)
                        : null;
        // It means that this is a custom CommandSource
        return Objects.requireNonNullElseGet(sender, () -> new ArclightDummyCommandSender(thus));
    }

    @Override
    public CommandSender bridge$getBukkitSender() {
        return getBukkitSender();
    }
}
