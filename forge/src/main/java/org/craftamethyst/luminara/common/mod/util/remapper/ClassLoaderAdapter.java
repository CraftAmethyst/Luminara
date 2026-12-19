package org.craftamethyst.luminara.common.mod.util.remapper;

import com.google.common.collect.ImmutableMap;

import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.craftamethyst.luminara.common.mod.util.log.LuminaraLog;
import org.craftamethyst.luminara.common.mod.util.remapper.generated.RemappingURLClassLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.net.URLClassLoader;
import java.util.Collection;
import java.util.Map;

public class ClassLoaderAdapter implements PluginTransformer {

    public static final ClassLoaderAdapter INSTANCE = new ClassLoaderAdapter();
    private static final Marker MARKER = MarkerManager.getMarker("CLADAPTER");
    private static final String CLASSLOADER = "java/lang/ClassLoader";

    private final Map<String, String> classLoaderTypes =
            ImmutableMap.<String, String>builder()
                    .put(
                            Type.getInternalName(URLClassLoader.class),
                            Type.getInternalName(RemappingURLClassLoader.class))
                    .build();

    @Override
    public void handleClass(
            ClassNode node, ClassLoaderRemapper remapper, ArclightRemapConfig config) {
        // Must handle all class loaders, or else we'll lose track of classloading
        for (MethodNode methodNode : node.methods) {
            for (AbstractInsnNode insnNode : methodNode.instructions) {
                if (insnNode.getOpcode() == Opcodes.NEW) {
                    TypeInsnNode typeInsnNode = (TypeInsnNode) insnNode;
                    String replace = classLoaderTypes.get(typeInsnNode.desc);
                    if (replace != null) {
                        AbstractInsnNode next = typeInsnNode.getNext();
                        while (next != null
                                && (next.getOpcode() != Opcodes.INVOKESPECIAL
                                        || !((MethodInsnNode) next).name.equals("<init>")
                                        || !((MethodInsnNode) next)
                                                .owner.equals(typeInsnNode.desc))) {
                            next = next.getNext();
                        }
                        if (next == null) continue;
                        LuminaraLog.LOGGER.debug(
                                MARKER,
                                "Found new {}/{} call in {} {}",
                                typeInsnNode.desc,
                                ((MethodInsnNode) next).name + ((MethodInsnNode) next).desc,
                                node.name,
                                methodNode.name + methodNode.desc);
                        ((MethodInsnNode) next).owner = replace;
                        typeInsnNode.desc = replace;
                    }
                }
            }
        }
        ClassInfo info = classInfo(node);
        if (info == null) return;
        LuminaraLog.LOGGER.debug(MARKER, "Transforming classloader class {}", node.name);
        if (!info.remapping) {
            implementIntf(node);
        }
        for (MethodNode methodNode : node.methods) {
            for (AbstractInsnNode insnNode : methodNode.instructions) {
                if (insnNode instanceof MethodInsnNode methodInsnNode) {
                    redirectDefineClass(node, methodInsnNode);
                    if (methodInsnNode.getOpcode() == Opcodes.INVOKESPECIAL
                            && methodNode.name.equals("<init>")
                            && methodInsnNode.name.equals("<init>")
                            && methodInsnNode.owner.equals(node.superName)) {
                        methodInsnNode.owner = info.superName;
                    }
                }
            }
        }
        node.superName = info.superName;
    }

    static boolean redirectDefineClass(ClassNode node, MethodInsnNode methodInsnNode) {
        if (methodInsnNode.getOpcode() != Opcodes.INVOKEVIRTUAL
                || !methodInsnNode.owner.equals(node.name)
                || !methodInsnNode.name.equals("defineClass")
                || !methodInsnNode.desc.equals(
                        "(Ljava/lang/String;[BIILjava/security/ProtectionDomain;)Ljava/lang/Class;")) {
            return false;
        }
        methodInsnNode.setOpcode(Opcodes.INVOKESTATIC);
        methodInsnNode.owner = Type.getInternalName(RemappingClassLoader.class);
        methodInsnNode.itf = true;
        methodInsnNode.desc =
                "(Ljava/lang/ClassLoader;Ljava/lang/String;[BIILjava/security/ProtectionDomain;)Ljava/lang/Class;";
        return true;
    }

    private void implementIntf(ClassNode node) {
        LuminaraLog.LOGGER.debug(
                MARKER, "Implementing RemappingClassLoader for class {}", node.name);
        FieldNode remapper =
                new FieldNode(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                        "remapper",
                        Type.getDescriptor(ClassLoaderRemapper.class),
                        null,
                        null);
        MethodNode getRemapper =
                new MethodNode(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC,
                        "getRemapper",
                        Type.getMethodDescriptor(Type.getType(ClassLoaderRemapper.class)),
                        null,
                        null);
        {
            InsnList list = new InsnList();
            LabelNode labelNode = new LabelNode();
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, remapper.name, remapper.desc));
            list.add(new JumpInsnNode(Opcodes.IFNONNULL, labelNode));
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new InsnNode(Opcodes.DUP));
            list.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            Type.getInternalName(ArclightRemapper.class),
                            "createClassLoaderRemapper",
                            Type.getMethodDescriptor(
                                    Type.getType(ClassLoaderRemapper.class),
                                    Type.getType(ClassLoader.class)),
                            false));
            list.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name, remapper.name, remapper.desc));
            list.add(labelNode);
            if ((node.version & 0xFFFF) >= Opcodes.V1_6) {
                list.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            }
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, remapper.name, remapper.desc));
            list.add(new InsnNode(Opcodes.ARETURN));
            getRemapper.instructions = list;
        }
        FieldNode remapConfig =
                new FieldNode(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                        "arclight$remapConfig",
                        Type.getDescriptor(ArclightRemapConfig.class),
                        null,
                        null);
        MethodNode getConfig =
                new MethodNode(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC,
                        "getRemapConfig",
                        Type.getMethodDescriptor(Type.getType(ArclightRemapConfig.class)),
                        null,
                        null);
        {
            final var config = Type.getInternalName(ArclightRemapConfig.class);

            /*
             * public ArclightRemapConfig getConfig() {
             *     if (arclight$remapConfig != null) {
             *         return arclight$remapConfig;
             *     }
             *     return arclight$remapConfig = new ArclightRemapConfig(RemappingClassLoader.needRemap(this));
             * }
             */
            InsnList list = new InsnList();
            LabelNode getfield = new LabelNode();
            LabelNode putfield = new LabelNode();
            LabelNode aret = new LabelNode();

            list.add(getfield);
            list.add(new LineNumberNode(-101, getfield));
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(
                    new FieldInsnNode(
                            Opcodes.GETFIELD, node.name, remapConfig.name, remapConfig.desc));
            list.add(new JumpInsnNode(Opcodes.IFNONNULL, aret));

            list.add(putfield);
            list.add(new LineNumberNode(-103, putfield));
            list.add(new TypeInsnNode(Opcodes.NEW, config));
            list.add(new InsnNode(Opcodes.DUP));
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            node.name,
                            "needRemap",
                            Type.getMethodDescriptor(
                                    Type.getType(boolean.class), Type.getType(ClassLoader.class))));
            list.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, config, "<init>", "(Z)V"));
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new InsnNode(Opcodes.SWAP));
            list.add(
                    new FieldInsnNode(
                            Opcodes.PUTFIELD, node.name, remapConfig.name, remapConfig.desc));

            list.add(aret);
            list.add(new LineNumberNode(-105, aret));
            if ((node.version & 0xFFFF) >= Opcodes.V1_6) {
                list.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            }
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(
                    new FieldInsnNode(
                            Opcodes.GETFIELD, node.name, remapConfig.name, remapConfig.desc));
            list.add(new InsnNode(Opcodes.ARETURN));
            getConfig.instructions = list;
            getConfig.visitMaxs(3, 1);
        }
        node.fields.add(remapper);
        node.fields.add(remapConfig);
        RemappingClassLoader.implementNeedRemap(node);
        node.methods.add(getRemapper);
        node.methods.add(getConfig);
        node.interfaces.add(Type.getInternalName(RemappingClassLoader.class));
    }

    private ClassInfo classInfo(ClassNode node) {
        ClassInfo info = new ClassInfo();
        Collection<String> parents = GlobalClassRepo.inheritanceProvider().getAll(node.superName);
        if (!isClassLoader(node.superName, parents)) return null;
        for (String s : classLoaderTypes.keySet()) {
            if (parents.contains(s)) {
                info.remapping = true;
                break;
            }
        }
        String s = classLoaderTypes.get(node.superName);
        if (s != null) {
            info.superName = s;
        } else {
            info.superName = node.superName;
        }
        return info;
    }

    static boolean isClassLoader(String superName, Collection<String> parents) {
        return CLASSLOADER.equals(superName)
                || Type.getInternalName(URLClassLoader.class).equals(superName)
                || parents.contains(CLASSLOADER);
    }

    private static class ClassInfo {

        private String superName;
        private boolean remapping;
    }
}
