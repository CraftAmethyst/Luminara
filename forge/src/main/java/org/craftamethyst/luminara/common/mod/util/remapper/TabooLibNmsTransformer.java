package org.craftamethyst.luminara.common.mod.util.remapper;

import org.craftamethyst.luminara.common.mod.util.TabooLibTransformerSupport;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Bridges TabooLib's runtime NMS translation into Luminara's remapper. */
public final class TabooLibNmsTransformer implements PluginTransformer {

    private static final String NMS_BASE_SUFFIX = "/api/nms/NMS";
    private static final String SERVER_UTIL_SUFFIX = "/taboolib/module/nms/MinecraftServerUtilKt";
    private static final String REMAP_TRANSLATION = "taboolib.module.nms.remap.RemapTranslation";
    private static final Map<ClassLoader, Boolean> INSTALLED = new WeakHashMap<>();

    @Override
    public void handleClass(
            ClassNode node, ClassLoaderRemapper remapper, ArclightRemapConfig config) {
        String nmsBaseName = TabooLibTransformerSupport.nmsBaseNameFromBukkitPlugin(node.name);
        if (nmsBaseName != null) {
            installOnLoad(node, nmsBaseName);
            return;
        }
        if (isTabooLibServerUtil(node.name)) {
            patchServerRunning(node);
            return;
        }
        if (!isTabooLibNmsBase(node.name) || hasInstallCall(node)) {
            return;
        }

        MethodNode clinit = null;
        for (MethodNode method : node.methods) {
            if (method.name.equals("<clinit>")) {
                clinit = method;
                break;
            }
        }
        if (clinit == null) {
            clinit = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
            node.methods.add(clinit);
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
        install.add(
                new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        Type.getInternalName(TabooLibNmsTransformer.class),
                        "install",
                        "(Ljava/lang/ClassLoader;)V",
                        false));
        clinit.instructions.insert(install);
    }

    private static void installOnLoad(ClassNode node, String nmsBaseName) {
        if (hasInstallCall(node)) {
            return;
        }
        for (MethodNode method : node.methods) {
            if (!method.name.equals("onLoad") || !method.desc.equals("()V")) {
                continue;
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
            install.add(new LdcInsnNode(nmsBaseName));
            install.add(
                    new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            Type.getInternalName(TabooLibNmsTransformer.class),
                            "install",
                            "(Ljava/lang/ClassLoader;Ljava/lang/String;)V",
                            false));
            method.instructions.insert(install);
            return;
        }
    }

    private static boolean isTabooLibNmsBase(String internalName) {
        return internalName.equals("api/nms/NMS") || internalName.endsWith(NMS_BASE_SUFFIX);
    }

    private static boolean isTabooLibServerUtil(String internalName) {
        return internalName.equals(SERVER_UTIL_SUFFIX.substring(1))
                || internalName.endsWith(SERVER_UTIL_SUFFIX);
    }

    private static boolean isTabooLibNmsClass(String className) {
        String internalName = className.replace('.', '/');
        return internalName.startsWith("taboolib/module/nms/")
                || internalName.contains("/taboolib/module/nms/")
                || internalName.startsWith("api/nms/")
                || internalName.contains("/api/nms/");
    }

    private static String remapTranslationName(String nmsBaseName) {
        String prefix = nmsBaseName.substring(0, nmsBaseName.length() - NMS_BASE_SUFFIX.length());
        return prefix.isEmpty()
                ? REMAP_TRANSLATION
                : prefix.replace('/', '.') + "." + REMAP_TRANSLATION;
    }

    private static boolean hasInstallCall(ClassNode node) {
        for (MethodNode method : node.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode methodInsn
                        && methodInsn.owner.equals(
                                Type.getInternalName(TabooLibNmsTransformer.class))
                        && methodInsn.name.equals("install")) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void install(ClassLoader pluginLoader, String nmsBaseName) {
        if (pluginLoader == null) {
            return;
        }
        synchronized (INSTALLED) {
            if (INSTALLED.containsKey(pluginLoader)) {
                return;
            }
            INSTALLED.put(pluginLoader, Boolean.TRUE);
        }

        try {
            String translationName = remapTranslationName(nmsBaseName);
            Class<?> translation;
            try {
                translation = Class.forName(translationName, false, pluginLoader);
            } catch (ClassNotFoundException missingRelocatedClass) {
                if (translationName.equals(REMAP_TRANSLATION)) {
                    throw missingRelocatedClass;
                }
                translation = Class.forName(REMAP_TRANSLATION, false, pluginLoader);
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
                                        case "toString" -> "TabooLibNmsTransformer";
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
                                ClassLoaderRemapper remapper =
                                        ArclightRemapper.createClassLoaderRemapper(pluginLoader);
                                byte[] remapped =
                                        remapper.remapClassFile(
                                                classBytes,
                                                new ClassRepoWrapper(
                                                        GlobalClassRepo.INSTANCE,
                                                        ArclightRemapConfig.PLUGIN),
                                                true);
                                remapped = RuntimeNmsNameFixer.remap(remapped, pluginLoader);
                                if (isTabooLibServerUtil(className.replace('.', '/'))) {
                                    ClassNode node = new ClassNode();
                                    new ClassReader(remapped).accept(node, 0);
                                    boolean patched = patchServerRunning(node);
                                    if (patched) {
                                        ClassWriter writer =
                                                new ClassWriter(ClassWriter.COMPUTE_MAXS);
                                        node.accept(writer);
                                        return writer.toByteArray();
                                    }
                                }
                                return remapped;
                            });
            transformers.add(transformer);
        } catch (ClassNotFoundException ignored) {
            synchronized (INSTALLED) {
                INSTALLED.remove(pluginLoader);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            synchronized (INSTALLED) {
                INSTALLED.remove(pluginLoader);
            }
            throw new IllegalStateException("Failed to install TabooLib NMS remapper", exception);
        }
    }

    public static void install(ClassLoader pluginLoader) {
        if (pluginLoader != null) {
            install(pluginLoader, TabooLibTransformerSupport.currentNmsBaseName(pluginLoader));
        }
    }

    private static boolean patchServerRunning(ClassNode node) {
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
        return changed;
    }
}
