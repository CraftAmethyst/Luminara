package org.craftamethyst.luminara.common.mod.util.remapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class RuntimeNmsNameFixerTest {

    @Test
    void mapsServerPlayerSystemMessageToForgeSrgName() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "fixture/TabooLibNms";
        node.superName = "java/lang/Object";

        MethodNode method =
                new MethodNode(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "send",
                        "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/Component;)V",
                        null,
                        null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(
                new MethodInsnNode(
                        Opcodes.INVOKEVIRTUAL,
                        "net/minecraft/server/level/ServerPlayer",
                        "sendSystemMessage",
                        "(Lnet/minecraft/network/chat/Component;)V",
                        false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(method);

        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        byte[] fixed = RuntimeNmsNameFixer.remap(writer.toByteArray(), getClass().getClassLoader());

        ClassNode result = new ClassNode();
        new ClassReader(fixed).accept(result, 0);
        MethodInsnNode invocation = (MethodInsnNode) result.methods.get(0).instructions.get(2);
        assertEquals("m_213846_", invocation.name);
    }
}
