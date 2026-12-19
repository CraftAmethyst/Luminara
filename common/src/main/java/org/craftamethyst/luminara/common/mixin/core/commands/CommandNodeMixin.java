package org.craftamethyst.luminara.common.mixin.core.commands;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;

import net.minecraft.commands.CommandSourceStack;

import org.craftamethyst.luminara.common.bridge.core.command.CommandNodeBridge;
import org.craftamethyst.luminara.common.bridge.core.command.CommandSourceBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;
import java.util.function.Predicate;

@Mixin(value = CommandNode.class, remap = false)
public class CommandNodeMixin<S> implements CommandNodeBridge {

    // @formatter:off
    @Shadow @Final private Map<String, CommandNode<S>> children;
    @Shadow @Final private Map<String, LiteralCommandNode<S>> literals;
    @Shadow @Final private Map<String, ArgumentCommandNode<S, ?>> arguments;
    @Shadow @Final private Predicate<S> requirement;
    @Unique public LiteralCommandNode<CommandSourceStack> clientNode;

    // @formatter:on

    /**
     * @author crystalWinter666
     * @reason pre-cache the node under test so Bukkit permission checks can resolve it.
     *     Semantically identical to the original requirement test.
     */
    @Overwrite
    public synchronized boolean canUse(final S source) {
        if (source instanceof CommandSourceBridge stack) {
            CommandNode<?> previousCommand = stack.bridge$getCurrentCommand();
            try {
                stack.bridge$setCurrentCommand((CommandNode<?>) (Object) this);
                return this.requirement.test(source);
            } finally {
                stack.bridge$setCurrentCommand(previousCommand);
            }
        }
        return this.requirement.test(source);
    }

    @Override
    public void bridge$removeCommand(String name) {
        this.children.remove(name);
        this.literals.remove(name);
        this.arguments.remove(name);
    }

    @Override
    public void bridge$setClientNode(LiteralCommandNode<CommandSourceStack> clientNode) {
        this.clientNode = clientNode;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> bridge$getClientNode() {
        return this.clientNode;
    }
}
