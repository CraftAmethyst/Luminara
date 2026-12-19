package org.craftamethyst.luminara.common.mod.util.remapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.md_5.specialsource.JarMapping;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

class ArclightRemapperTest {

    @Test
    void loadsWholeMappingWhenSpecialSourceWorkaroundEntryIsAbsent() throws Exception {
        JarMapping mapping = new JarMapping();

        BukkitMappingLoader.load(
                mapping,
                "CL: legacy/Plugin current/Plugin\nFD: legacy/Plugin/name current/Plugin/name\n");

        assertEquals("legacy/Plugin", mapping.classes.get("current/Plugin"));
    }

    @Test
    void loadsTheGeneratedRuntimeMappingResource() throws Exception {
        JarMapping mapping = new JarMapping();
        InputStream resource = getClass().getResourceAsStream("/bukkit_srg.srg");
        assertNotNull(resource, "generated Bukkit mappings must be on the Forge runtime classpath");

        String content;
        try (resource) {
            content = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
        }
        BukkitMappingLoader.load(mapping, content);

        assertEquals(
                "net/minecraft/server/level/ChunkMap",
                mapping.classes.get("net/minecraft/server/level/ChunkTracker"));
    }

    @Test
    void keepsAlreadyMappedNmsMethodDescriptorsStable() {
        String descriptor = "(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Registry;";
        ClassNode node = new ClassNode();
        node.name = "example/AlreadyMapped";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "lookup", "()V", null, null);
        method.instructions.add(
                new MethodInsnNode(
                        Opcodes.INVOKEINTERFACE,
                        "net/minecraft/core/RegistryAccess$Frozen",
                        "m_175515_",
                        descriptor,
                        true));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(method);

        CraftBukkitVersionRemapper.INSTANCE.handleClass(node, null, ArclightRemapConfig.PLUGIN);

        MethodInsnNode invocation = (MethodInsnNode) method.instructions.getFirst();
        assertEquals(descriptor, invocation.desc);
    }

    @Test
    void adaptsClassLoadersThatDirectlyExtendUrlClassLoader() {
        assertTrue(ClassLoaderAdapter.isClassLoader("java/net/URLClassLoader", Set.of()));
        assertTrue(ClassLoaderAdapter.isClassLoader("java/lang/ClassLoader", Set.of()));
    }

    @Test
    void classLoaderRepoResolvesClassesFromTheParentLoader() throws Exception {
        String internalName = ClassLoaderRepo.class.getName().replace('.', '/');
        try (URLClassLoader classLoader =
                new URLClassLoader(new URL[0], ClassLoaderRepo.class.getClassLoader())) {
            ClassNode node = new ClassLoaderRepo(classLoader).findClass(internalName);

            assertNotNull(node);
            assertEquals(internalName, node.name);
        }
    }

    @Test
    void routesDynamicClassDefinitionsThroughTheRemapper() {
        ClassNode node = new ClassNode();
        node.name = "example/DynamicClassLoader";
        MethodInsnNode invocation =
                new MethodInsnNode(
                        Opcodes.INVOKEVIRTUAL,
                        node.name,
                        "defineClass",
                        "(Ljava/lang/String;[BIILjava/security/ProtectionDomain;)Ljava/lang/Class;",
                        false);

        assertTrue(ClassLoaderAdapter.redirectDefineClass(node, invocation));
        assertEquals(Opcodes.INVOKESTATIC, invocation.getOpcode());
        assertTrue(invocation.itf);
        assertEquals(
                "org/craftamethyst/luminara/common/mod/util/remapper/RemappingClassLoader",
                invocation.owner);
        assertEquals(
                "(Ljava/lang/ClassLoader;Ljava/lang/String;[BIILjava/security/ProtectionDomain;)Ljava/lang/Class;",
                invocation.desc);
    }
}
