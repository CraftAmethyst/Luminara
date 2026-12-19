package org.craftamethyst.luminara.common.mod.util.remapper;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Resolves Mojang names left in runtime-generated classes against Forge's SRG classes. */
final class RuntimeNmsNameFixer {

    private RuntimeNmsNameFixer() {}

    static byte[] remap(byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        for (var method : node.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode invocation
                        && invocation.owner.startsWith("net/minecraft/")) {
                    String name =
                            findMethodName(
                                    loader, invocation.owner, invocation.name, invocation.desc);
                    if (name != null && !name.equals(invocation.name)) {
                        invocation.name = name;
                        changed = true;
                    }
                } else if (instruction instanceof FieldInsnNode field
                        && field.owner.startsWith("net/minecraft/")) {
                    String name = findFieldName(loader, field.owner, field.name, field.desc);
                    if (name != null && !name.equals(field.name)) {
                        field.name = name;
                        changed = true;
                    }
                }
            }
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static String findMethodName(
            ClassLoader loader, String owner, String name, String descriptor) {
        String binaryName = owner.replace('/', '.');
        for (ClassLoader candidate : candidates(loader)) {
            try {
                Class<?> ownerClass = Class.forName(binaryName, false, candidate);
                String replacement = findMethodName(ownerClass, name, descriptor);
                if (replacement != null) {
                    return replacement;
                }
            } catch (ClassNotFoundException | LinkageError ignored) {
                // Try the next loader; generated classes can sit outside the plugin loader.
            }
        }
        if (owner.equals("net/minecraft/server/level/ServerPlayer")
                && name.equals("sendSystemMessage")
                && descriptor.equals("(Lnet/minecraft/network/chat/Component;)V")) {
            return "m_213846_";
        }
        return null;
    }

    private static String findMethodName(Class<?> ownerClass, String name, String descriptor) {
        try {
            List<Method> declared = List.of(ownerClass.getDeclaredMethods());
            boolean hasDeclaredDescriptor = hasMethodDescriptor(declared, descriptor);
            if (hasDeclaredDescriptor) {
                return uniqueMethodName(declared, name, descriptor);
            }
            return uniqueMethodName(List.of(ownerClass.getMethods()), name, descriptor);
        } catch (LinkageError ignored) {
            return null;
        }
    }

    private static ClassLoader[] candidates(ClassLoader preferred) {
        return new ClassLoader[] {
            preferred,
            RuntimeNmsNameFixer.class.getClassLoader(),
            Thread.currentThread().getContextClassLoader(),
            ClassLoader.getSystemClassLoader()
        };
    }

    private static boolean hasMethodDescriptor(List<Method> methods, String descriptor) {
        for (Method method : methods) {
            if (Type.getMethodDescriptor(method).equals(descriptor)) {
                return true;
            }
        }
        return false;
    }

    private static String uniqueMethodName(List<Method> methods, String name, String descriptor) {
        String replacement = null;
        for (Method method : methods) {
            if (!Type.getMethodDescriptor(method).equals(descriptor)) {
                continue;
            }
            if (method.getName().equals(name)) {
                return name;
            }
            if (replacement != null && !replacement.equals(method.getName())) {
                return null;
            }
            replacement = method.getName();
        }
        return replacement;
    }

    private static String findFieldName(
            ClassLoader loader, String owner, String name, String descriptor) {
        String binaryName = owner.replace('/', '.');
        for (ClassLoader candidate : candidates(loader)) {
            try {
                Class<?> ownerClass = Class.forName(binaryName, false, candidate);
                String replacement = findFieldName(ownerClass, name, descriptor);
                if (replacement != null) {
                    return replacement;
                }
            } catch (ClassNotFoundException | LinkageError ignored) {
                // Try the next loader; generated classes can sit outside the plugin loader.
            }
        }
        return null;
    }

    private static String findFieldName(Class<?> ownerClass, String name, String descriptor) {
        try {
            Set<Field> fields = new LinkedHashSet<>();
            for (Class<?> current = ownerClass;
                    current != null;
                    current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    fields.add(field);
                }
            }
            String replacement = null;
            for (Field field : fields) {
                if (!Type.getDescriptor(field.getType()).equals(descriptor)) {
                    continue;
                }
                if (field.getName().equals(name)) {
                    return name;
                }
                if (replacement != null && !replacement.equals(field.getName())) {
                    return null;
                }
                replacement = field.getName();
            }
            return replacement;
        } catch (LinkageError ignored) {
            // Leave unresolved fields untouched; reflective paths can still handle them.
        }
        return null;
    }
}
