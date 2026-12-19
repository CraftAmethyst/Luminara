package org.craftamethyst.luminara.common.mod.compat;

import com.mojang.brigadier.tree.CommandNode;

import org.craftamethyst.luminara.common.bridge.core.command.CommandNodeBridge;

public class CommandNodeHooks {

    public static void removeCommand(CommandNode<?> node, String command) {
        ((CommandNodeBridge) node).bridge$removeCommand(command);
    }

    public static <S> boolean canUse(CommandNode<S> node, S source) {
        return node.canUse(source);
    }
}
