package org.craftamethyst.luminara.common.mod.util.remapper.patcher.integrated;

import io.izzel.arclight.api.PluginPatcher;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

public final class Essentials {

    private Essentials() {}

    public static void handleLoggerInitialization(ClassNode node, PluginPatcher.ClassRepo repo) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("onEnable") || !method.desc.equals("()V")) {
                continue;
            }
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode invocation)
                        || invocation.getOpcode() != Opcodes.INVOKESTATIC
                        || !invocation.owner.equals("com/earth2me/essentials/EssentialsLogger")) {
                    continue;
                }
                if (invocation.name.equals("getLoggerProvider")
                        && invocation.desc.equals(
                                "(Lorg/bukkit/plugin/Plugin;)Lnet/ess3/provider/LoggerProvider;")) {
                    invocation.owner =
                            "org/craftamethyst/luminara/common/mod/compat/EssentialsCompatibility";
                    invocation.name = "pluginLogger";
                    invocation.desc = "(Lorg/bukkit/plugin/Plugin;)Ljava/util/logging/Logger;";
                    invocation.itf = false;
                } else if (invocation.name.equals("updatePluginLogger")
                        && invocation.desc.equals("(Lorg/bukkit/plugin/Plugin;)V")) {
                    method.instructions.set(instruction, new InsnNode(Opcodes.POP));
                }
            }
            return;
        }
    }

    public static void handleNmsVersion(ClassNode node, PluginPatcher.ClassRepo repo) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("fromString")
                    || !method.desc.equals(
                            "(Ljava/lang/String;)Lnet/ess3/nms/refl/ReflUtil$NMSVersion;")) {
                continue;
            }

            InsnList discoverCraftBukkitVersion = new InsnList();
            discoverCraftBukkitVersion.add(new VarInsnNode(Opcodes.ALOAD, 0));
            discoverCraftBukkitVersion.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "org/craftamethyst/luminara/common/mod/compat/EssentialsCompatibility",
                            "normalizeNmsVersion",
                            "(Ljava/lang/String;)Ljava/lang/String;",
                            false));
            discoverCraftBukkitVersion.add(new VarInsnNode(Opcodes.ASTORE, 0));
            method.instructions.insert(discoverCraftBukkitVersion);
            return;
        }
    }

    public static void handleServerSupportProbe(ClassNode node, PluginPatcher.ClassRepo repo) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("getServerSupportStatus")
                    || !method.desc.equals(
                            "()Lcom/earth2me/essentials/utils/VersionUtil$SupportStatus;")) {
                continue;
            }
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode invocation)
                        || invocation.getOpcode() != Opcodes.INVOKESTATIC) {
                    continue;
                }
                if (invocation.owner.equals("java/lang/Class")
                        && invocation.name.equals("forName")
                        && invocation.desc.equals("(Ljava/lang/String;)Ljava/lang/Class;")) {
                    method.instructions.insertBefore(
                            invocation,
                            new LdcInsnNode(org.objectweb.asm.Type.getObjectType(node.name)));
                    invocation.owner =
                            "org/craftamethyst/luminara/common/mod/compat/EssentialsCompatibility";
                    invocation.name = "probeServerClass";
                    invocation.desc = "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Class;";
                    invocation.itf = false;
                } else if (invocation.name.equals("redirectClassForName")
                        && invocation.desc.equals("(Ljava/lang/String;)Ljava/lang/Class;")) {
                    method.instructions.insertBefore(
                            invocation,
                            new LdcInsnNode(org.objectweb.asm.Type.getObjectType(node.name)));
                    invocation.owner =
                            "org/craftamethyst/luminara/common/mod/compat/EssentialsCompatibility";
                    invocation.name = "probeServerClass";
                    invocation.desc = "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Class;";
                    invocation.itf = false;
                } else if (invocation.name.equals("redirectClassForName")
                        && invocation.desc.equals(
                                "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;")) {
                    invocation.owner =
                            "org/craftamethyst/luminara/common/mod/compat/EssentialsCompatibility";
                    invocation.name = "probeServerClass";
                    invocation.itf = false;
                }
            }
            return;
        }
    }
}
