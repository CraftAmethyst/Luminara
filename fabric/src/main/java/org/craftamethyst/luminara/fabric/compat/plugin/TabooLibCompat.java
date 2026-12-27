package org.craftamethyst.luminara.fabric.compat.plugin;

import org.craftamethyst.luminara.common.mod.util.TabooLibTransformerSupport;
import org.craftamethyst.luminara.fabric.compat.PluginRuntimePatches;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** TabooLib compatibility transforms for plugin-loaded bytecode. */
public final class TabooLibCompat {

    private static final String ESSENTIALS_NMS_VERSION = "net/ess3/nms/refl/ReflUtil$NMSVersion";
    private static final String ESSENTIALS_VERSION_UTIL =
            "com/earth2me/essentials/utils/VersionUtil";
    private static final String ESSENTIALS_MAIN = "com/earth2me/essentials/Essentials";
    private static final String WORLDEDIT_IMPL_LOADER =
            "com/sk89q/worldedit/bukkit/adapter/BukkitImplLoader";
    private static final String WORLDEDIT_REFRACTION =
            "com/sk89q/worldedit/bukkit/adapter/Refraction";
    private static final String WORLDEDIT_ADAPTER =
            "com/sk89q/worldedit/bukkit/adapter/impl/v1_20_R1/PaperweightAdapter";
    private static final String TABOOLIB_NMS_BASE_SUFFIX = "/api/nms/NMS";
    private static final String TABOOLIB_SERVER_UTIL_SUFFIX =
            "/taboolib/module/nms/MinecraftServerUtilKt";
    private static final String TABOOLIB_REMAP_TRANSLATION =
            "taboolib.module.nms.remap.RemapTranslation";
    private static final Map<ClassLoader, Boolean> INSTALLED_NMS_TRANSFORMERS = new WeakHashMap<>();

    private TabooLibCompat() {}

    public static byte[] transform(String internalName, byte[] classBytes) {
        String nmsBaseName = TabooLibTransformerSupport.nmsBaseNameFromBukkitPlugin(internalName);
        byte[] transformed = classBytes;
        if (nmsBaseName != null) {
            transformed = addNmsTransformerInstall(classBytes, nmsBaseName);
        } else if (isTabooLibNmsBase(internalName)) {
            transformed = addNmsTransformerInstall(classBytes);
        } else if (isTabooLibServerUtil(internalName)) {
            transformed = patchTabooLibServerRunning(classBytes);
        }
        if (isTabooLibNmsClass(internalName)) {
            transformed = patchTabooLibReflection(transformed);
        } else if (internalName.equals(ESSENTIALS_NMS_VERSION)
                || internalName.equals(WORLDEDIT_IMPL_LOADER)
                || internalName.equals(WORLDEDIT_REFRACTION)
                || internalName.equals(ESSENTIALS_VERSION_UTIL)
                || internalName.equals(ESSENTIALS_MAIN)) {
            transformed = patchClass(internalName, transformed);
        }
        return transformed;
    }

    private static byte[] patchTabooLibReflection(byte[] classBytes) {
        ClassReader reader = new ClassReader(classBytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            for (var instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode invocation)
                        || invocation.getOpcode() != Opcodes.INVOKESTATIC
                        || !invocation.owner.equals("java/lang/Class")
                        || !invocation.name.equals("forName")) {
                    continue;
                }
                if (invocation.desc.equals(
                        "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;")) {
                    invocation.owner = Type.getInternalName(PluginRuntimePatches.class);
                    invocation.name = "forName";
                    invocation.itf = false;
                    changed = true;
                } else if (invocation.desc.equals("(Ljava/lang/String;)Ljava/lang/Class;")) {
                    method.instructions.insertBefore(
                            instruction, new LdcInsnNode(Type.getObjectType(node.name)));
                    invocation.owner = Type.getInternalName(PluginRuntimePatches.class);
                    invocation.name = "forName";
                    invocation.desc = "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Class;";
                    invocation.itf = false;
                    changed = true;
                }
            }
        }
        if (!changed) {
            return classBytes;
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] addNmsTransformerInstall(byte[] classBytes) {
        return addNmsTransformerInstall(classBytes, null);
    }

    private static byte[] addNmsTransformerInstall(byte[] classBytes, String nmsBaseName) {
        ClassReader reader = new ClassReader(classBytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        MethodNode targetMethod = null;
        for (MethodNode method : node.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode invocation
                        && invocation.owner.equals(Type.getInternalName(TabooLibCompat.class))
                        && invocation.name.equals("installTabooLibNmsTransformer")) {
                    return classBytes;
                }
            }
            if (nmsBaseName == null && method.name.equals("<clinit>")) {
                targetMethod = method;
            } else if (nmsBaseName != null
                    && method.name.equals("onLoad")
                    && method.desc.equals("()V")) {
                targetMethod = method;
            }
        }

        if (targetMethod == null) {
            if (nmsBaseName != null) {
                return classBytes;
            }
            targetMethod = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            targetMethod.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(targetMethod);
        }

        InsnList install = new InsnList();
        install.add(new LdcInsnNode(Type.getObjectType(node.name)));
        install.add(
                new MethodInsnNode(
                        Opcodes.INVOKEVIRTUAL,
                        "java/lang/Class",
                        "getClassLoader",
                        "()Ljava/lang/ClassLoader;",
                        false));
        String descriptor = "(Ljava/lang/ClassLoader;)V";
        if (nmsBaseName != null) {
            install.add(new LdcInsnNode(nmsBaseName));
            descriptor = "(Ljava/lang/ClassLoader;Ljava/lang/String;)V";
        }
        install.add(
                new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        Type.getInternalName(TabooLibCompat.class),
                        "installTabooLibNmsTransformer",
                        descriptor,
                        false));
        targetMethod.instructions.insert(install);

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isTabooLibNmsBase(String internalName) {
        return internalName.equals("api/nms/NMS")
                || internalName.endsWith(TABOOLIB_NMS_BASE_SUFFIX);
    }

    private static boolean isTabooLibServerUtil(String internalName) {
        return internalName.equals(TABOOLIB_SERVER_UTIL_SUFFIX.substring(1))
                || internalName.endsWith(TABOOLIB_SERVER_UTIL_SUFFIX);
    }

    private static boolean isTabooLibNmsClass(String className) {
        String internalName = className.replace('.', '/');
        return internalName.startsWith("taboolib/module/nms/")
                || internalName.contains("/taboolib/module/nms/")
                || internalName.startsWith("api/nms/")
                || internalName.contains("/api/nms/");
    }

    private static String remapTranslationName(String nmsBaseName) {
        String unrelocatedName = TABOOLIB_NMS_BASE_SUFFIX.substring(1);
        if (nmsBaseName.equals(unrelocatedName)) {
            return TABOOLIB_REMAP_TRANSLATION;
        }
        String prefix =
                nmsBaseName.substring(0, nmsBaseName.length() - TABOOLIB_NMS_BASE_SUFFIX.length());
        return prefix.isEmpty()
                ? TABOOLIB_REMAP_TRANSLATION
                : prefix.replace('/', '.') + "." + TABOOLIB_REMAP_TRANSLATION;
    }

    public static void installTabooLibNmsTransformer(ClassLoader pluginLoader, String nmsBaseName) {
        if (pluginLoader == null) {
            return;
        }
        synchronized (INSTALLED_NMS_TRANSFORMERS) {
            if (INSTALLED_NMS_TRANSFORMERS.containsKey(pluginLoader)) {
                return;
            }
            INSTALLED_NMS_TRANSFORMERS.put(pluginLoader, Boolean.TRUE);
        }

        try {
            String translationName = remapTranslationName(nmsBaseName);
            Class<?> translation;
            try {
                translation = Class.forName(translationName, false, pluginLoader);
            } catch (ClassNotFoundException missingRelocatedClass) {
                if (translationName.equals(TABOOLIB_REMAP_TRANSLATION)) {
                    throw missingRelocatedClass;
                }
                translation = Class.forName(TABOOLIB_REMAP_TRANSLATION, false, pluginLoader);
            }
            Class<?> companionClass =
                    Class.forName(translation.getName() + "$Companion", false, pluginLoader);
            Field companionField = translation.getField("Companion");
            Object companion = companionField.get(null);
            Method getter = companionClass.getMethod("getExtraTransformers");
            @SuppressWarnings("unchecked")
            List<Object> transformers = (List<Object>) getter.invoke(companion);
            Class<?> function2 = TabooLibTransformerSupport.callbackInterface(getter);
            Object transformer =
                    Proxy.newProxyInstance(
                            function2.getClassLoader(),
                            new Class<?>[] {function2},
                            (proxy, method, args) -> {
                                if (method.getDeclaringClass() == Object.class) {
                                    return switch (method.getName()) {
                                        case "toString" -> "FabricTabooLibNmsTransformer";
                                        case "hashCode" -> System.identityHashCode(proxy);
                                        case "equals" -> proxy == args[0];
                                        default -> null;
                                    };
                                }
                                if (!method.getName().equals("invoke")) {
                                    return method.invoke(proxy, args);
                                }
                                String className = (String) args[0];
                                byte[] classBytes = (byte[]) args[1];
                                if (!isTabooLibNmsClass(className)) {
                                    return classBytes;
                                }
                                return PluginRuntimePatches.transform(
                                        className, classBytes, 0, classBytes.length);
                            });
            transformers.add(transformer);
        } catch (ClassNotFoundException ignored) {
            synchronized (INSTALLED_NMS_TRANSFORMERS) {
                INSTALLED_NMS_TRANSFORMERS.remove(pluginLoader);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            synchronized (INSTALLED_NMS_TRANSFORMERS) {
                INSTALLED_NMS_TRANSFORMERS.remove(pluginLoader);
            }
            throw new IllegalStateException("Failed to install TabooLib NMS remapper", exception);
        }
    }

    public static void installTabooLibNmsTransformer(ClassLoader pluginLoader) {
        if (pluginLoader != null) {
            installTabooLibNmsTransformer(
                    pluginLoader, TabooLibTransformerSupport.currentNmsBaseName(pluginLoader));
        }
    }

    private static byte[] patchTabooLibServerRunning(byte[] classBytes) {
        ClassReader reader = new ClassReader(classBytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("isBukkitServerRunning")
                    || Type.getReturnType(method.desc).getSort() != Type.BOOLEAN) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            if (method.localVariables != null) {
                method.localVariables.clear();
            }
            method.instructions.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "org/bukkit/Bukkit",
                            "getServer",
                            "()Lorg/bukkit/Server;",
                            false));
            method.instructions.add(
                    new TypeInsnNode(
                            Opcodes.CHECKCAST,
                            "org/craftamethyst/luminara/common/bridge/bukkit/CraftServerBridge"));
            method.instructions.add(
                    new MethodInsnNode(
                            Opcodes.INVOKEINTERFACE,
                            "org/craftamethyst/luminara/common/bridge/bukkit/CraftServerBridge",
                            "bridge$isBukkitServerRunning",
                            "()Z",
                            true));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            changed = true;
        }
        if (!changed) {
            return classBytes;
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchClass(String internalName, byte[] classBytes) {
        ClassReader reader = new ClassReader(classBytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        boolean changed;
        if (internalName.equals(ESSENTIALS_NMS_VERSION)) {
            changed = patchEssentialsVersion(node);
        } else if (internalName.equals(WORLDEDIT_IMPL_LOADER)) {
            changed = patchWorldEditAdapter(node);
        } else if (internalName.equals(WORLDEDIT_REFRACTION)) {
            changed = patchWorldEditRefraction(node);
        } else if (internalName.equals(ESSENTIALS_MAIN)) {
            changed = patchEssentialsLogger(node);
        } else {
            changed = patchEssentialsServerProbe(node);
        }
        if (!changed) {
            return classBytes;
        }

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean patchEssentialsLogger(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("onEnable") || !method.desc.equals("()V")) {
                continue;
            }
            boolean changed = false;
            for (var instruction : method.instructions) {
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
                    changed = true;
                } else if (invocation.name.equals("updatePluginLogger")
                        && invocation.desc.equals("(Lorg/bukkit/plugin/Plugin;)V")) {
                    method.instructions.set(instruction, new InsnNode(Opcodes.POP));
                    changed = true;
                }
            }
            return changed;
        }
        return false;
    }

    private static boolean patchEssentialsServerProbe(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("getServerSupportStatus")
                    || !method.desc.equals(
                            "()Lcom/earth2me/essentials/utils/VersionUtil$SupportStatus;")) {
                continue;
            }
            for (var instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode invocation)
                        || invocation.getOpcode() != Opcodes.INVOKESTATIC) {
                    continue;
                }
                if (invocation.owner.equals("java/lang/Class")
                        && invocation.name.equals("forName")
                        && invocation.desc.equals("(Ljava/lang/String;)Ljava/lang/Class;")) {
                    method.instructions.insertBefore(
                            instruction, new LdcInsnNode(Type.getObjectType(node.name)));
                    invocation.owner =
                            "org/craftamethyst/luminara/common/mod/compat/EssentialsCompatibility";
                    invocation.name = "probeServerClass";
                    invocation.desc = "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Class;";
                    invocation.itf = false;
                }
            }
            return true;
        }
        return false;
    }

    private static boolean patchEssentialsVersion(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("fromString")
                    || !method.desc.equals(
                            "(Ljava/lang/String;)Lnet/ess3/nms/refl/ReflUtil$NMSVersion;")) {
                continue;
            }

            InsnList discovery = new InsnList();
            discovery.add(new VarInsnNode(Opcodes.ALOAD, 0));
            discovery.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            Type.getInternalName(TabooLibCompat.class),
                            "normalizeEssentialsNmsVersion",
                            "(Ljava/lang/String;)Ljava/lang/String;",
                            false));
            discovery.add(new VarInsnNode(Opcodes.ASTORE, 0));
            method.instructions.insert(discovery);
            return true;
        }
        return false;
    }

    private static boolean patchWorldEditAdapter(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("loadAdapter")
                    || !method.desc.equals(
                            "()Lcom/sk89q/worldedit/bukkit/adapter/BukkitImplAdapter;")) {
                continue;
            }

            LabelNode useConfiguredAdapter = new LabelNode();
            InsnList selectAdapter = new InsnList();
            selectAdapter.add(new VarInsnNode(Opcodes.ALOAD, 0));
            selectAdapter.add(
                    new FieldInsnNode(
                            Opcodes.GETFIELD, node.name, "customCandidate", "Ljava/lang/String;"));
            selectAdapter.add(new JumpInsnNode(Opcodes.IFNONNULL, useConfiguredAdapter));
            selectAdapter.add(new TypeInsnNode(Opcodes.NEW, WORLDEDIT_ADAPTER));
            selectAdapter.add(new InsnNode(Opcodes.DUP));
            selectAdapter.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESPECIAL, WORLDEDIT_ADAPTER, "<init>", "()V", false));
            selectAdapter.add(new InsnNode(Opcodes.ARETURN));
            selectAdapter.add(useConfiguredAdapter);
            selectAdapter.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(selectAdapter);
            return true;
        }
        return false;
    }

    private static boolean patchWorldEditRefraction(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("pickName")
                    || !method.desc.equals(
                            "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;")) {
                continue;
            }
            method.instructions.clear();
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            Type.getInternalName(PluginRuntimePatches.class),
                            "mapNamedMemberName",
                            "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
                            false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            return true;
        }
        return false;
    }

    public static String normalizeEssentialsNmsVersion(String version) {
        return version.equals("v") ? "v1_20_R1" : version;
    }
}
