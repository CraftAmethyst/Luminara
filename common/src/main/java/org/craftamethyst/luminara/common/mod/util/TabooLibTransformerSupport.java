package org.craftamethyst.luminara.common.mod.util;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;

/** Reflection helpers for TabooLib APIs whose dependencies may be relocated by plugins. */
public final class TabooLibTransformerSupport {

    private static final String TABOOLIB_BUKKIT_PLUGIN_SUFFIX = "/taboolib/platform/BukkitPlugin";

    private TabooLibTransformerSupport() {}

    public static String nmsBaseNameFromBukkitPlugin(String internalName) {
        String unrelocatedName = TABOOLIB_BUKKIT_PLUGIN_SUFFIX.substring(1);
        if (!internalName.equals(unrelocatedName)
                && !internalName.endsWith(TABOOLIB_BUKKIT_PLUGIN_SUFFIX)) {
            return null;
        }
        String prefix = internalName.substring(0, internalName.length() - unrelocatedName.length());
        return prefix.isEmpty() ? "api/nms/NMS" : prefix + "api/nms/NMS";
    }

    public static String currentNmsBaseName(ClassLoader pluginLoader) {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(
                        frames ->
                                frames.map(StackWalker.StackFrame::getDeclaringClass)
                                        .filter(type -> type.getClassLoader() == pluginLoader)
                                        .map(Class::getName)
                                        .filter(
                                                name ->
                                                        name.equals("api.nms.NMS")
                                                                || name.endsWith(".api.nms.NMS"))
                                        .map(name -> name.replace('.', '/'))
                                        .findFirst())
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "TabooLib NMS hook was called outside an api.nms.NMS"
                                            + " initializer"));
    }

    public static Class<?> callbackInterface(Method transformerListGetter) {
        Type returnType = transformerListGetter.getGenericReturnType();
        if (!(returnType instanceof ParameterizedType listType)) {
            throw new IllegalArgumentException(
                    "TabooLib transformer getter must return a parameterized list");
        }
        Type[] elementTypes = listType.getActualTypeArguments();
        if (elementTypes.length != 1) {
            throw new IllegalArgumentException(
                    "TabooLib transformer getter must return a single-parameter list");
        }
        Class<?> callbackType = rawClass(elementTypes[0]);
        if (!callbackType.isInterface()) {
            throw new IllegalArgumentException(
                    "TabooLib transformer callback type must be an interface");
        }
        return callbackType;
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof WildcardType wildcard) {
            Type[] upperBounds = wildcard.getUpperBounds();
            if (upperBounds.length != 1) {
                throw new IllegalArgumentException(
                        "Unsupported TabooLib transformer wildcard type");
            }
            return rawClass(upperBounds[0]);
        }
        if (type instanceof ParameterizedType parameterizedType) {
            return rawClass(parameterizedType.getRawType());
        }
        if (type instanceof Class<?> typeClass) {
            return typeClass;
        }
        throw new IllegalArgumentException(
                "Unsupported TabooLib transformer callback type: " + type);
    }
}
