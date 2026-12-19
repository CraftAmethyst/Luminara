package org.craftamethyst.luminara.common.mod.mixins;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class AdventureTitlePatcher {

    private static final String TITLE_CLASS = "net.kyori.adventure.title.Title";
    private static final String TITLE_COMPONENTS_TICKS_DESC =
            "(Lnet/kyori/adventure/text/Component;Lnet/kyori/adventure/text/Component;III)Lnet/kyori/adventure/title/Title;";

    private AdventureTitlePatcher() {}

    public static void patch(String targetClassName, ClassNode targetClass) {
        if (!TITLE_CLASS.equals(targetClassName)
                || hasMethod(targetClass, "title", TITLE_COMPONENTS_TICKS_DESC)) {
            return;
        }

        MethodNode method =
                new MethodNode(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "title",
                        TITLE_COMPONENTS_TICKS_DESC,
                        null,
                        null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        for (int local = 2; local <= 4; local++) {
            method.instructions.add(new VarInsnNode(Opcodes.ILOAD, local));
            method.instructions.add(new InsnNode(Opcodes.I2L));
            method.instructions.add(new LdcInsnNode(50L));
            method.instructions.add(new InsnNode(Opcodes.LMUL));
            method.instructions.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "java/time/Duration",
                            "ofMillis",
                            "(J)Ljava/time/Duration;",
                            false));
        }
        method.instructions.add(
                new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        "net/kyori/adventure/title/Title$Times",
                        "times",
                        "(Ljava/time/Duration;Ljava/time/Duration;Ljava/time/Duration;)Lnet/kyori/adventure/title/Title$Times;",
                        true));
        method.instructions.add(
                new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        "net/kyori/adventure/title/Title",
                        "title",
                        "(Lnet/kyori/adventure/text/Component;Lnet/kyori/adventure/text/Component;Lnet/kyori/adventure/title/Title$Times;)Lnet/kyori/adventure/title/Title;",
                        true));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 8;
        method.maxLocals = 5;
        targetClass.methods.add(method);
    }

    private static boolean hasMethod(ClassNode classNode, String name, String desc) {
        for (MethodNode method : classNode.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }
}
