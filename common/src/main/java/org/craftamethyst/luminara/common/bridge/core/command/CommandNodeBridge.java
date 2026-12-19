package org.craftamethyst.luminara.common.bridge.core.command;

import com.mojang.brigadier.tree.LiteralCommandNode;

import net.minecraft.commands.CommandSourceStack;

public interface CommandNodeBridge {

    void bridge$removeCommand(String name);

    void bridge$setClientNode(LiteralCommandNode<CommandSourceStack> clientNode);

    LiteralCommandNode<CommandSourceStack> bridge$getClientNode();
}
