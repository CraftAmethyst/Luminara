package org.craftamethyst.luminara.common.mod.util.remapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.izzel.arclight.api.PluginPatcher;

import org.craftamethyst.luminara.common.mod.util.TabooLibTransformerSupport;
import org.craftamethyst.luminara.common.mod.util.remapper.api.nms.NMS;
import org.craftamethyst.luminara.common.mod.util.remapper.patcher.ArclightPluginPatcher;
import org.craftamethyst.luminara.common.mod.util.remapper.patcher.PluginLoggerTransformer;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.lang.reflect.Method;
import java.util.List;
import java.util.function.BiFunction;

class RemapperPipelineTest {

    @Test
    void fixesCoreTransformerOrderAndMakesItImmutable() {
        PluginPatcher patcher =
                new PluginPatcher() {
                    @Override
                    public void handleClass(
                            org.objectweb.asm.tree.ClassNode classNode,
                            PluginPatcher.ClassRepo classRepo) {}
                };

        List<PluginTransformer> pipeline = RemapperPipeline.create(true, List.of(patcher));

        assertEquals(
                List.of(
                        CraftBukkitVersionRemapper.class,
                        ArclightInterfaceInvokerGen.class,
                        ArclightRedirectAdapter.class,
                        ClassLoaderAdapter.class,
                        TabooLibNmsTransformer.class,
                        ArclightPluginPatcher.class),
                pipeline.stream().map(Object::getClass).toList());
        assertThrows(UnsupportedOperationException.class, () -> pipeline.clear());
    }

    @Test
    void insertsLoggerTransformerOnlyWithoutJulBridge() {
        List<PluginTransformer> pipeline = RemapperPipeline.create(false, List.of());

        assertEquals(
                List.of(
                        CraftBukkitVersionRemapper.class,
                        ArclightInterfaceInvokerGen.class,
                        ArclightRedirectAdapter.class,
                        ClassLoaderAdapter.class,
                        TabooLibNmsTransformer.class,
                        PluginLoggerTransformer.class,
                        ArclightPluginPatcher.class),
                pipeline.stream().map(Object::getClass).toList());
    }

    @Test
    void replacesTabooLibServerRunningLookupWithLifecycleBridgeForRelocatedNamespace() {
        ClassNode node = new ClassNode();
        node.name = "com/example/plugin/taboolib/module/nms/MinecraftServerUtilKt";
        node.superName = "java/lang/Object";
        MethodNode method =
                new MethodNode(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "isBukkitServerRunning",
                        "()Z",
                        null,
                        null);
        method.instructions.add(new InsnNode(Opcodes.ICONST_0));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(method);

        new TabooLibNmsTransformer().handleClass(node, null, ArclightRemapConfig.PLUGIN);

        MethodInsnNode getServer = (MethodInsnNode) method.instructions.getFirst();
        assertEquals(Opcodes.INVOKESTATIC, getServer.getOpcode());
        assertEquals("org/bukkit/Bukkit", getServer.owner);
        assertEquals("getServer", getServer.name);
        assertEquals("()Lorg/bukkit/Server;", getServer.desc);
        TypeInsnNode bridgeCast = (TypeInsnNode) method.instructions.get(1);
        assertEquals(Opcodes.CHECKCAST, bridgeCast.getOpcode());
        assertEquals(
                "org/craftamethyst/luminara/common/bridge/bukkit/CraftServerBridge",
                bridgeCast.desc);
        MethodInsnNode running = (MethodInsnNode) method.instructions.get(2);
        assertEquals(Opcodes.INVOKEINTERFACE, running.getOpcode());
        assertEquals(bridgeCast.desc, running.owner);
        assertEquals("bridge$isBukkitServerRunning", running.name);
        assertEquals("()Z", running.desc);
        assertTrue(method.instructions.getLast() instanceof InsnNode);
        assertEquals(Opcodes.IRETURN, method.instructions.getLast().getOpcode());
    }

    @Test
    void installsTabooLibNmsTransformerBeforeBootstrapLifecycle() {
        ClassNode node = new ClassNode();
        node.name = "com/example/plugin/taboolib/platform/BukkitPlugin";
        node.superName = "org/bukkit/plugin/java/JavaPlugin";
        MethodNode onLoad = new MethodNode(Opcodes.ACC_PUBLIC, "onLoad", "()V", null, null);
        onLoad.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(onLoad);

        new TabooLibNmsTransformer().handleClass(node, null, ArclightRemapConfig.PLUGIN);

        assertEquals(
                "com/example/plugin/api/nms/NMS",
                TabooLibTransformerSupport.nmsBaseNameFromBukkitPlugin(node.name));
        assertTrue(onLoad.instructions.getFirst() instanceof LdcInsnNode);
        MethodInsnNode getClassLoader = (MethodInsnNode) onLoad.instructions.get(1);
        assertEquals("getClassLoader", getClassLoader.name);
        assertTrue(onLoad.instructions.get(2) instanceof LdcInsnNode);
        assertEquals(
                "com/example/plugin/api/nms/NMS", ((LdcInsnNode) onLoad.instructions.get(2)).cst);
        MethodInsnNode install = (MethodInsnNode) onLoad.instructions.get(3);
        assertEquals(Type.getInternalName(TabooLibNmsTransformer.class), install.owner);
        assertEquals("install", install.name);
        assertEquals("(Ljava/lang/ClassLoader;Ljava/lang/String;)V", install.desc);
    }

    @Test
    void discoversTransformerCallbackInterfaceFromRelocatedGenericSignature() throws Exception {
        Method getter = TransformerCallbackFixture.class.getDeclaredMethod("getTransformers");

        assertEquals(BiFunction.class, TabooLibTransformerSupport.callbackInterface(getter));
    }

    @Test
    void recoversNmsBaseNameForCachedOneArgumentHook() {
        assertEquals(
                "org/craftamethyst/luminara/common/mod/util/remapper/api/nms/NMS",
                NMS.currentBaseName());
    }

    private static final class TransformerCallbackFixture {
        private static List<? extends BiFunction<? super String, ? super byte[], ? extends byte[]>>
                getTransformers() {
            return List.of();
        }
    }
}
