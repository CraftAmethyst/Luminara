package org.craftamethyst.luminara.fabric.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.MappingResolver;

import org.craftamethyst.luminara.fabric.compat.plugin.TabooLibCompat;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Maps plugin bytecode references from Bukkit's named namespace to Fabric's runtime namespace. */
public final class PluginRuntimePatches {

    private static final String NAMED_NAMESPACE = "named";
    private static final String CRAFTBUKKIT_PREFIX = "org/bukkit/craftbukkit/";
    private static final String CRAFTBUKKIT_DOT_PREFIX = "org.bukkit.craftbukkit.";
    private static final Pattern CRAFTBUKKIT_VERSION = Pattern.compile("v\\d+_\\d+_R\\d+");
    private static final Map<String, String> LEGACY_MINECRAFT_CLASSES =
            loadLegacyMinecraftClasses();
    private static final Map<String, List<String>> MINECRAFT_INHERITANCE =
            loadMinecraftInheritance();
    private static final MinecraftNames MINECRAFT_NAMES = loadMinecraftNames();

    private PluginRuntimePatches() {}

    public static byte[] transform(String name, byte[] bytes, int offset, int length) {
        String internalName = name.replace('.', '/');
        byte[] classBytes =
                offset == 0 && length == bytes.length
                        ? bytes
                        : Arrays.copyOfRange(bytes, offset, offset + length);
        byte[] patched = TabooLibCompat.transform(internalName, classBytes);
        return remapMinecraftReferences(patched);
    }

    public static Class<?> forName(String name, boolean initialize, ClassLoader loader)
            throws ClassNotFoundException {
        return Class.forName(remapMinecraftClassName(name), initialize, loader);
    }

    public static Class<?> forName(String name, Class<?> caller) throws ClassNotFoundException {
        return forName(name, true, caller.getClassLoader());
    }

    private static String remapMinecraftClassName(String name) {
        String internalName = name.replace('.', '/');
        if (!internalName.startsWith("net/minecraft/")) {
            return name;
        }
        return remapMinecraftClass(internalName, FabricLoader.getInstance().getMappingResolver())
                .replace('/', '.');
    }

    private static byte[] remapMinecraftReferences(byte[] bytes) {
        MappingResolver mappings = FabricLoader.getInstance().getMappingResolver();
        String runtimeNamespace = mappings.getCurrentRuntimeNamespace();
        boolean remapMinecraft =
                !runtimeNamespace.equals(NAMED_NAMESPACE)
                        && (mappings.getNamespaces().contains(NAMED_NAMESPACE)
                                || !MINECRAFT_NAMES.classes.isEmpty())
                        && containsMinecraftReference(bytes);
        boolean remapCraftBukkit = containsCraftBukkitReference(bytes);
        if (!remapMinecraft && !remapCraftBukkit) {
            return bytes;
        }

        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(
                new ClassRemapper(
                        writer,
                        new Remapper() {
                            @Override
                            public String map(String internalName) {
                                String craftBukkitName = remapCraftBukkitName(internalName, '/');
                                if (!craftBukkitName.equals(internalName)) {
                                    return craftBukkitName;
                                }
                                if (!remapMinecraft) {
                                    return internalName;
                                }
                                if (!internalName.startsWith("net/minecraft/")) {
                                    return internalName;
                                }
                                return remapMinecraftClass(internalName, mappings);
                            }

                            @Override
                            public String mapMethodName(
                                    String owner, String name, String descriptor) {
                                if (!remapMinecraft || !owner.startsWith("net/minecraft/")) {
                                    return name;
                                }
                                owner = legacyMinecraftClass(owner);
                                descriptor = remapLegacyMethodDescriptor(descriptor);
                                String mapped =
                                        mappedMethodInHierarchy(
                                                MINECRAFT_NAMES.officialMethodDescriptors,
                                                owner,
                                                name,
                                                descriptor);
                                if (mapped == null) {
                                    mapped =
                                            MINECRAFT_NAMES.officialMethodDescriptorsGlobal.get(
                                                    name + "#" + descriptor);
                                }
                                if (mapped == null) {
                                    mapped =
                                            mappedMethodInHierarchy(
                                                    MINECRAFT_NAMES.methodDescriptors,
                                                    owner,
                                                    name,
                                                    descriptor);
                                }
                                if (mapped != null) {
                                    return mapped;
                                }
                                if (mappings.getNamespaces().contains(NAMED_NAMESPACE)) {
                                    String resolved =
                                            mappings.mapMethodName(
                                                    NAMED_NAMESPACE,
                                                    owner.replace('/', '.'),
                                                    name,
                                                    descriptor);
                                    if (!resolved.equals(name)) {
                                        return resolved;
                                    }
                                }
                                mapped =
                                        MINECRAFT_NAMES.namedMethodDescriptors.get(
                                                name + "#" + descriptor);
                                if (mapped == null) {
                                    mapped = MINECRAFT_NAMES.methods.get(owner + "#" + name);
                                }
                                if (mapped == null) {
                                    mapped =
                                            MINECRAFT_NAMES.officialMethods.get(owner + "#" + name);
                                }
                                return mapped == null ? name : mapped;
                            }

                            @Override
                            public String mapFieldName(
                                    String owner, String name, String descriptor) {
                                if (!remapMinecraft || !owner.startsWith("net/minecraft/")) {
                                    return name;
                                }
                                owner = legacyMinecraftClass(owner);
                                if (mappings.getNamespaces().contains(NAMED_NAMESPACE)) {
                                    String mapped =
                                            mappings.mapFieldName(
                                                    NAMED_NAMESPACE,
                                                    owner.replace('/', '.'),
                                                    name,
                                                    descriptor);
                                    if (!mapped.equals(name)) {
                                        return mapped;
                                    }
                                }
                                String mapped = MINECRAFT_NAMES.fields.get(owner + "#" + name);
                                if (mapped == null) {
                                    mapped = MINECRAFT_NAMES.officialFields.get(owner + "#" + name);
                                }
                                return mapped == null ? name : mapped;
                            }

                            @Override
                            public Object mapValue(Object value) {
                                if (value instanceof String className) {
                                    String craftBukkitName = remapCraftBukkitName(className, '.');
                                    if (!craftBukkitName.equals(className)) {
                                        return craftBukkitName;
                                    }
                                    craftBukkitName = remapCraftBukkitName(className, '/');
                                    if (!craftBukkitName.equals(className)) {
                                        return craftBukkitName;
                                    }
                                    if (!remapMinecraft) {
                                        return super.mapValue(value);
                                    }
                                    if (className.startsWith("net.minecraft.")) {
                                        return remapMinecraftClass(
                                                        className.replace('.', '/'), mappings)
                                                .replace('/', '.');
                                    }
                                    if (className.startsWith("net/minecraft/")) {
                                        return remapMinecraftClass(className, mappings);
                                    }
                                }
                                return super.mapValue(value);
                            }
                        }),
                0);
        return writer.toByteArray();
    }

    private static String remapMinecraftClass(String internalName, MappingResolver mappings) {
        String namedInternalName = legacyMinecraftClass(internalName);
        String runtimeName = MINECRAFT_NAMES.classes.get(namedInternalName);
        if (runtimeName != null) {
            return runtimeName;
        }

        String officialName = namedInternalName.replace('/', '.');
        if (mappings.getNamespaces().contains(NAMED_NAMESPACE)) {
            String mapped = mappings.mapClassName(NAMED_NAMESPACE, officialName);
            if (!mapped.equals(officialName)) {
                return mapped.replace('.', '/');
            }
        }

        return namedInternalName;
    }

    private static String legacyMinecraftClass(String internalName) {
        return LEGACY_MINECRAFT_CLASSES.getOrDefault(internalName, internalName);
    }

    private static String mappedMethodInHierarchy(
            Map<String, String> methods, String owner, String name, String descriptor) {
        ArrayDeque<String> hierarchy = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        hierarchy.add(owner);
        while (!hierarchy.isEmpty()) {
            String current = hierarchy.removeFirst();
            if (!visited.add(current)) {
                continue;
            }
            String mapped = methods.get(current + "#" + name + "#" + descriptor);
            if (mapped != null) {
                return mapped;
            }
            hierarchy.addAll(MINECRAFT_INHERITANCE.getOrDefault(current, List.of()));
        }
        return null;
    }

    private static String remapLegacyMethodDescriptor(String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        for (int i = 0; i < arguments.length; i++) {
            arguments[i] = remapLegacyType(arguments[i]);
        }
        Type returnType = remapLegacyType(Type.getReturnType(descriptor));
        return Type.getMethodDescriptor(returnType, arguments);
    }

    private static Type remapLegacyType(Type type) {
        if (type.getSort() == Type.OBJECT) {
            String internalName = legacyMinecraftClass(type.getInternalName());
            return internalName.equals(type.getInternalName())
                    ? type
                    : Type.getObjectType(internalName);
        }
        if (type.getSort() == Type.ARRAY) {
            Type elementType = remapLegacyType(type.getElementType());
            if (!elementType.equals(type.getElementType())) {
                return Type.getType("[".repeat(type.getDimensions()) + elementType.getDescriptor());
            }
        }
        return type;
    }

    private static Map<String, String> loadLegacyMinecraftClasses() {
        Map<String, String> classes = new HashMap<>();
        try (var resource = PluginRuntimePatches.class.getResourceAsStream("/bukkit_srg.srg")) {
            if (resource == null) {
                return Map.of();
            }
            try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank() || Character.isWhitespace(line.charAt(0))) {
                        continue;
                    }
                    String[] names = line.split("\\s+");
                    if (names.length == 2
                            && names[0].startsWith("net/minecraft/")
                            && names[1].startsWith("net/minecraft/")) {
                        classes.put(names[0], names[1]);
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read Bukkit Minecraft mappings", exception);
        }
        return Map.copyOf(classes);
    }

    private static Map<String, List<String>> loadMinecraftInheritance() {
        Map<String, List<String>> parents = new HashMap<>();
        try (var resource = PluginRuntimePatches.class.getResourceAsStream("/inheritanceMap.txt")) {
            if (resource == null) {
                return Map.of();
            }
            try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank() || line.stripLeading().startsWith("#")) {
                        continue;
                    }
                    String[] names = line.trim().split("\\s+");
                    if (names.length > 1
                            && names[0].startsWith("net/minecraft/")
                            && Arrays.stream(names, 1, names.length)
                                    .allMatch(name -> name.startsWith("net/minecraft/"))) {
                        List<String> supertypes =
                                new ArrayList<>(Arrays.asList(names).subList(1, names.length));
                        parents.put(names[0], List.copyOf(supertypes));
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to read Minecraft inheritance mappings", exception);
        }
        return Map.copyOf(parents);
    }

    private static MinecraftNames loadMinecraftNames() {
        Map<String, String> classes = new HashMap<>();
        Map<String, String> fields = new HashMap<>();
        Map<String, String> methods = new HashMap<>();
        Map<String, String> officialFields = new HashMap<>();
        Map<String, String> officialMethods = new HashMap<>();
        Map<String, String> methodDescriptors = new HashMap<>();
        Map<String, String> officialMethodDescriptors = new HashMap<>();
        Map<String, String> namedMethodDescriptors = new HashMap<>();
        Map<String, String> officialMethodDescriptorsGlobal = new HashMap<>();
        Set<String> ambiguousMethods = new java.util.HashSet<>();
        Set<String> ambiguousOfficialMethods = new java.util.HashSet<>();
        Set<String> ambiguousNamed = new java.util.HashSet<>();
        Set<String> ambiguousOfficial = new java.util.HashSet<>();
        try (var resource =
                PluginRuntimePatches.class.getResourceAsStream("/named-intermediary.tiny")) {
            if (resource == null) {
                return new MinecraftNames(
                        Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(),
                        Map.of(), Map.of());
            }
            try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    String[] names = line.split("\\t", -1);
                    if (names.length == 3 && names[0].equals("C")) {
                        classes.put(names[1], names[2]);
                    } else if (names.length == 4 && names[0].equals("F")) {
                        fields.put(names[1] + "#" + names[2], names[3]);
                    } else if (names.length == 4 && names[0].equals("M")) {
                        putUnique(
                                methods,
                                ambiguousMethods,
                                names[1] + "#" + names[2],
                                names[3]);
                    } else if (names.length == 5 && names[0].equals("MD")) {
                        methodDescriptors.put(names[1] + "#" + names[2] + "#" + names[4], names[3]);
                        putUnique(
                                namedMethodDescriptors,
                                ambiguousNamed,
                                names[2] + "#" + names[4],
                                names[3]);
                    } else if (names.length == 4 && names[0].equals("OF")) {
                        officialFields.put(names[1] + "#" + names[2], names[3]);
                    } else if (names.length == 4 && names[0].equals("OM")) {
                        putUnique(
                                officialMethods,
                                ambiguousOfficialMethods,
                                names[1] + "#" + names[2],
                                names[3]);
                    } else if (names.length == 5 && names[0].equals("OMD")) {
                        officialMethodDescriptors.put(
                                names[1] + "#" + names[2] + "#" + names[4], names[3]);
                        putUnique(
                                officialMethodDescriptorsGlobal,
                                ambiguousOfficial,
                                names[2] + "#" + names[4],
                                names[3]);
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to read Fabric runtime Minecraft mappings", exception);
        }
        return new MinecraftNames(
                Map.copyOf(classes),
                Map.copyOf(fields),
                Map.copyOf(methods),
                Map.copyOf(officialFields),
                Map.copyOf(officialMethods),
                Map.copyOf(methodDescriptors),
                Map.copyOf(officialMethodDescriptors),
                Map.copyOf(namedMethodDescriptors),
                Map.copyOf(officialMethodDescriptorsGlobal));
    }

    private static void putUnique(
            Map<String, String> map, Set<String> ambiguous, String key, String value) {
        if (ambiguous.contains(key)) {
            return;
        }
        String previous = map.putIfAbsent(key, value);
        if (previous != null && !previous.equals(value)) {
            map.remove(key);
            ambiguous.add(key);
        }
    }

    private static void putUnique(Map<String, String> map, String key, String value) {
        String previous = map.putIfAbsent(key, value);
        if (previous != null && !previous.equals(value)) {
            map.remove(key);
        }
    }

    private record MinecraftNames(
            Map<String, String> classes,
            Map<String, String> fields,
            Map<String, String> methods,
            Map<String, String> officialFields,
            Map<String, String> officialMethods,
            Map<String, String> methodDescriptors,
            Map<String, String> officialMethodDescriptors,
            Map<String, String> namedMethodDescriptors,
            Map<String, String> officialMethodDescriptorsGlobal) {}

    private static boolean containsMinecraftReference(byte[] bytes) {
        byte[] needle = "net/minecraft/".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] dottedNeedle = "net.minecraft.".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        if (contains(bytes, dottedNeedle)) {
            return true;
        }
        for (int i = 0; i <= bytes.length - needle.length; i++) {
            int j = 0;
            while (j < needle.length && bytes[i + j] == needle[j]) {
                j++;
            }
            if (j == needle.length) {
                return true;
            }
        }
        return false;
    }

    public static String mapNamedMemberName(String namedName, String fallback) {
        String mapped = null;
        for (Map.Entry<String, String> entry : MINECRAFT_NAMES.methods.entrySet()) {
            if (entry.getKey().endsWith("#" + namedName)) {
                if (mapped != null && !mapped.equals(entry.getValue())) {
                    return fallback;
                }
                mapped = entry.getValue();
            }
        }
        for (Map.Entry<String, String> entry : MINECRAFT_NAMES.fields.entrySet()) {
            if (entry.getKey().endsWith("#" + namedName)) {
                if (mapped != null && !mapped.equals(entry.getValue())) {
                    return fallback;
                }
                mapped = entry.getValue();
            }
        }
        return mapped == null ? fallback : mapped;
    }

    private static boolean containsCraftBukkitReference(byte[] bytes) {
        return contains(
                        bytes,
                        (CRAFTBUKKIT_PREFIX + "v")
                                .getBytes(java.nio.charset.StandardCharsets.US_ASCII))
                || contains(
                        bytes,
                        (CRAFTBUKKIT_DOT_PREFIX + "v")
                                .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    private static boolean contains(byte[] bytes, byte[] needle) {
        for (int i = 0; i <= bytes.length - needle.length; i++) {
            int j = 0;
            while (j < needle.length && bytes[i + j] == needle[j]) {
                j++;
            }
            if (j == needle.length) {
                return true;
            }
        }
        return false;
    }

    private static String remapCraftBukkitName(String name, char separator) {
        String prefix = separator == '/' ? CRAFTBUKKIT_PREFIX : CRAFTBUKKIT_DOT_PREFIX;
        if (!name.startsWith(prefix)) {
            return name;
        }
        int versionEnd = name.indexOf(separator, prefix.length());
        String version =
                versionEnd < 0
                        ? name.substring(prefix.length())
                        : name.substring(prefix.length(), versionEnd);
        if (!CRAFTBUKKIT_VERSION.matcher(version).matches()) {
            return name;
        }
        return prefix + "v" + (versionEnd < 0 ? "" : name.substring(versionEnd));
    }
}
